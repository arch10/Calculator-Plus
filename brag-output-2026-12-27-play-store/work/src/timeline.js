// One clock for picture and sound, in seconds. At 120 BPM a beat is half a second.
// Google Play autoplays the first 30 seconds, so that is the whole video.
(function (g) {
  const BPM = 120, FPS = 60, dur = 30;
  // [second, key, text, result]: output of the app's own handleClick() and getResult(), one key press at a time
  const T = rows => rows.map(([t, key, text, result]) => ({ t, key, text, result }));
  g.TL = {
    BPM, FPS, dur, beat: 60 / BPM,
    title: 0, titleKeys: T([[.5, '8', '8', ''], [1, '+', '8+', '8'], [1.5, '×', '8×', '8'], [2, '4', '8×4', '32']]),
    missed: 3, missedKeys: T([[3.5, '2', '2', ''], [4, '(', '2×(', '2'], [4.5, '3', '2×(3', '6'], [4.75, '+', '2×(3+', '6'], [5, '4', '2×(3+4', '14']]), missedFix: 5,
    open: 6.5, openKeys: T([[7, '5', '5', ''], [7.25, '×', '5×', '5'], [7.5, '(', '5×(', '5'], [7.75, '8', '5×(8', '40'], [8, '+', '5×(8+', '40'], [8.25, '2', '5×(8+2', '50']]), openFix: 8.5,
    typo: 10, typoKeys: T([[10, '', '17×24', '408'], [12, 'del', '1×24', '24'], [12.5, '9', '19×24', '456']]), tapAt: 11.5,
    science: 14, pull: [14.75, 15.75], scienceKeys: T([[16, '√', '√', ''], [16.25, '1', '√1', '1'], [16.5, '4', '√14', '3.741657'], [16.75, '4', '√144', '12']]),
    history: 18, swipe: [18.75, 19.75], pick: 20.5, back: [20.6, 21.4],
    colors: 22.5, accents: [{ t: 23, a: 'Teal' }, { t: 23.75, a: 'Orange' }, { t: 24.5, a: 'Magenta' }], dark: 25.25,
    outro: 26.5,
    note: { '1': 70, '2': 73, '3': 75, '4': 77, '5': 73, '8': 80, '9': 82, '+': 77, '×': 80, '(': 82, '√': 85, del: 65 },
  };
})(globalThis);
