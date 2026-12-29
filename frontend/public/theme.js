// Runs before the first paint so that the page does not flash the wrong theme.
document.documentElement.dataset.theme = localStorage.getItem('codebridge-theme') === 'light' ? 'light' : 'dark';
