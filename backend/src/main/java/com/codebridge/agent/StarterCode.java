package com.codebridge.agent;

import com.codebridge.execution.Language;
import com.codebridge.problems.Problem;
import com.codebridge.users.SkillLevel;
import java.util.stream.Collectors;

/** Starter code for the editor. Beginners get structure and comments, advanced students get almost nothing. */
public final class StarterCode {
    private StarterCode() {}

    public static String of(Problem problem, Language language, SkillLevel level) {
        String mark = language == Language.PYTHON ? "# " : "// ";
        String pad = language == Language.JAVA ? "        " : "    ";
        String body = switch (level) {
            case BEGINNER -> comment(pad + mark, "Step 1: read the input. " + problem.getInputFormat())
                    + comment(pad + mark, "Step 2: follow the steps of your pseudocode.")
                    + comment(pad + mark, "Step 3: print the result. " + problem.getOutputFormat());
            case INTERMEDIATE -> pad + mark + "Read the input, solve the problem and print the result.\n";
            case ADVANCED -> "";
        };
        return switch (language) {
            case PYTHON -> level == SkillLevel.ADVANCED ? "" : "def main():\n" + body + "    pass\n\n\nmain()\n";
            case JAVA -> (level == SkillLevel.ADVANCED ? "" : "import java.util.*;\n\n")
                    + "public class Main {\n    public static void main(String[] args) {\n"
                    + (level == SkillLevel.ADVANCED ? "" : "        Scanner in = new Scanner(System.in);\n") + body + "    }\n}\n";
            case C -> "#include <stdio.h>\n\nint main(void) {\n" + body + "    return 0;\n}\n";
            case CPP -> (level == SkillLevel.ADVANCED ? "#include <iostream>\n" : "#include <iostream>\n#include <vector>\n#include <string>\n")
                    + "using namespace std;\n\nint main() {\n" + body + "    return 0;\n}\n";
        };
    }

    private static String comment(String prefix, String text) {
        return text.lines().map(l -> prefix + l + "\n").collect(Collectors.joining());
    }
}
