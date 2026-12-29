/*
 * Runs one untrusted command and reports what happened. The server starts it as root, and it gives up every
 * right before the command begins.
 *
 *   sandbox REPORT UID GID CPU_SECONDS WALL_SECONDS MEMORY_KB FILE_KB command [arguments]
 *
 * MEMORY_KB 0 means no limit on address space. Java needs that, and gets its limit from -Xmx instead.
 * REPORT is an open file descriptor. It receives one line: "exit code, signal, timed out, CPU milliseconds, peak memory in KB".
 */
#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <grp.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <sys/prctl.h>
#include <sys/resource.h>
#include <sys/wait.h>
#include <unistd.h>

#define MAX_PROCESSES 64

static void fail(const char *what) {
    perror(what);
    _exit(120);
}

static void limit(int resource, rlim_t soft, rlim_t hard) {
    struct rlimit value = {soft, hard};
    if (setrlimit(resource, &value) != 0) fail("setrlimit");
}

static void become(uid_t uid, gid_t gid) {
    if (setgroups(0, NULL) != 0 || setresgid(gid, gid, gid) != 0 || setresuid(uid, uid, uid) != 0) fail("change user");
}

/* Ends every process of this user, also those that left the process group. A user is never shared by two runs. */
static void kill_all_of(uid_t uid, gid_t gid) {
    pid_t killer = fork();
    if (killer < 0) fail("fork");
    if (killer == 0) {
        become(uid, gid);
        kill(-1, SIGKILL); /* reaches all of them at once, so a program cannot fork its way out */
        _exit(0);
    }
    waitpid(killer, NULL, 0);
}

static void start_command(uid_t uid, gid_t gid, rlim_t cpu, rlim_t memory_kb, rlim_t file_kb, int report, char **command) {
    /* When memory runs out, the kernel should end this program and not the server. */
    int score = open("/proc/self/oom_score_adj", O_WRONLY);
    if (score >= 0) {
        if (write(score, "1000", 4) < 0) perror("oom_score_adj");
        close(score);
    }
    limit(RLIMIT_CPU, cpu, cpu + 1);
    limit(RLIMIT_FSIZE, file_kb * 1024, file_kb * 1024);
    limit(RLIMIT_NPROC, MAX_PROCESSES, MAX_PROCESSES);
    limit(RLIMIT_NOFILE, 128, 128);
    limit(RLIMIT_CORE, 0, 0);
    limit(RLIMIT_MSGQUEUE, 0, 0);
    limit(RLIMIT_STACK, 64 << 20, 64 << 20);
    if (memory_kb > 0) limit(RLIMIT_AS, memory_kb * 1024, memory_kb * 1024);

    sigset_t none;
    sigemptyset(&none);
    sigprocmask(SIG_SETMASK, &none, NULL);
    setsid();
    become(uid, gid);
    if (prctl(PR_SET_NO_NEW_PRIVS, 1, 0, 0, 0) != 0) fail("no_new_privs");
    close(report);
    char *environment[] = {"PATH=/usr/local/bin:/usr/bin:/bin", "LANG=C.UTF-8", "HOME=/nonexistent", "TMPDIR=.", "PYTHONDONTWRITEBYTECODE=1", NULL};
    execvpe(command[0], command, environment);
    fail("start program");
}

int main(int argc, char **argv) {
    if (argc < 9) {
        fprintf(stderr, "usage: sandbox REPORT UID GID CPU_SECONDS WALL_SECONDS MEMORY_KB FILE_KB command...\n");
        return 2;
    }
    int report = atoi(argv[1]);
    uid_t uid = (uid_t) atoi(argv[2]);
    gid_t gid = (gid_t) atoi(argv[3]);
    if (uid < 1000 || gid < 1000) return 2;

    sigset_t child_ended;
    sigemptyset(&child_ended);
    sigaddset(&child_ended, SIGCHLD);
    sigprocmask(SIG_BLOCK, &child_ended, NULL);

    pid_t child = fork();
    if (child < 0) fail("fork");
    if (child == 0) start_command(uid, gid, atol(argv[4]), atol(argv[6]), atol(argv[7]), report, argv + 8);

    struct timespec wall = {.tv_sec = atol(argv[5])};
    int timed_out = sigtimedwait(&child_ended, NULL, &wall) < 0 && errno == EAGAIN;
    if (timed_out) kill_all_of(uid, gid);

    int status;
    struct rusage used;
    if (wait4(child, &status, 0, &used) < 0) fail("wait");
    kill_all_of(uid, gid); /* background processes that the program left behind */

    long cpu_ms = (used.ru_utime.tv_sec + used.ru_stime.tv_sec) * 1000 + (used.ru_utime.tv_usec + used.ru_stime.tv_usec) / 1000;
    dprintf(report, "%d %d %d %ld %ld\n", WIFEXITED(status) ? WEXITSTATUS(status) : -1,
            WIFSIGNALED(status) ? WTERMSIG(status) : 0, timed_out, cpu_ms, used.ru_maxrss);
    return 0;
}
