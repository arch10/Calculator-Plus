// One clock for picture and sound, in seconds. At 120 BPM a beat is half a second, so every scene starts on a beat.
(function (g) {
  const BPM = 120, FPS = 60, dur = 60;
  // [second, key, text, result]: output of the app's own handleClick() and getResult(), one key press at a time
  const T = rows => rows.map(([t, key, text, result]) => ({ t, key, text, result }));
  g.TL = {
    BPM, FPS, dur, beat: 60 / BPM,
    old: T([[1, '1', '1', ''], [1.5, '7', '17', ''], [2, '×', '17×', '17'], [2.5, '2', '17×2', '34'], [3, '4', '17×24', '408']]),
    // the wipe goes to the middle, waits there, and lands on the drop of the music
    wipe: [4.6, 5.6, 7.1, 8], icon: 10, iconWipe: [10.9, 11.7],
    title1: 13,
    typo: 16, typoKeys: T([[16, '', '17×24', '408'], [18.25, 'del', '1×24', '24'], [18.75, '9', '19×24', '456']]), tapAt: 17.5,
    science: 20, pull: [21, 22], scienceKeys: T([[22.5, '√', '√', ''], [22.75, '1', '√1', '1'], [23, '4', '√14', '3.741657'], [23.25, '4', '√144', '12']]),
    history: 25, swipe: [26, 27], pick: 28, back: [28.1, 28.9],
    paste: 30, hold: 31.25, menu: 31.6, tapPaste: 32.5,
    colors: 34, accents: [{ t: 35, a: 'Teal' }, { t: 36, a: 'Orange' }, { t: 37, a: 'Magenta' }],
    numbers: 38, styles: [[38, '1,234,567.89'], [39.25, '1’234’567.89'], [40.5, '1\u00a0234\u00a0567,89']],
    title2: 42,
    missed: 44, missedKeys: T([[45, '2', '2', ''], [45.5, '(', '2×(', '2'], [46, '3', '2×(3', '6'], [46.25, '+', '2×(3+', '6'], [46.5, '4', '2×(3+4', '14']]), missedFix: 46.5,
    open: 48, openKeys: T([[48.75, '5', '5', ''], [49, '×', '5×', '5'], [49.25, '(', '5×(', '5'], [49.5, '8', '5×(8', '40'], [49.75, '+', '5×(8+', '40'], [50, '2', '5×(8+2', '50']]), openFix: 50.25,
    plus: 52, extras: [['=', 'Live results'], ['MR', 'Memory keys'], ['brightness', 'Dark theme'], ['.00', 'Up to 10 decimals']].map(([k, text], i) => ({ k, text, t: 52.75 + i * .5 })),
    outro: 56,
    note: { '0': 68, '1': 70, '2': 73, '3': 75, '4': 77, '5': 73, '8': 80, '9': 82, '7': 78, '+': 77, '×': 80, '(': 82, '√': 85, del: 65 },
  };
})(globalThis);
