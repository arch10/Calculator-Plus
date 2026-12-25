// One beat grid for picture and sound. All times are in beats, counted from the first frame.
(function (g) {
  const BPM = 130, BEATS = 54, FPS = 60;
  const range = (n, from, step) => Array.from({ length: n }, (_, i) => from + i * step);
  const typed = (keys, times, texts, results) =>
    keys.map((k, i) => ({ key: k, b: times[i], text: texts[i], result: results[i] }));

  // Texts and results are the output of the app's own handleClick() and getResult().
  const live = typed(
    ['1', '2', '9', '9', '−', '3', '0', '%'], range(8, 12, 0.5),
    ['1', '12', '129', '1,299', '1,299−', '1,299−3', '1,299−30', '1,299−30%'],
    ['1', '12', '129', '1,299', '1,299', '1,296', '1,269', '909.3']);
  const science = typed(
    ['sin', '3', '0', ')', '×', '2', '^', '1', '0'], range(9, 19, 0.5),
    ['sin(', 'sin(3', 'sin(30', 'sin(30)', 'sin(30)×', 'sin(30)×2', 'sin(30)×2^', 'sin(30)×2^1', 'sin(30)×2^10'],
    ['', '0.052336', '0.5', '0.5', '0.5', '1', '1', '1', '512']);
  const answer = typed(
    ['8', '÷', '2', '(', '2', '+', '2', ')'], [40, 40.5, 41, 41.5, 43, 43.5, 44, 45],
    ['8', '8÷', '8÷2', '8÷2×(', '8÷2×(2', '8÷2×(2+', '8÷2×(2+2', '8÷2×(2+2)'],
    ['8', '8', '4', '4', '8', '8', '16', '16']);
  const EQUALS = 46;

  g.TL = {
    BPM, BEATS, FPS, beat: 60 / BPM, dur: BEATS * 60 / BPM,
    hookChars: ['8', '÷', '2', '(', '2', '+', '2', ')'].map((c, i) => ({ c, b: i * 0.25 })),
    live, science, answer, EQUALS,
    pull: [16.75, 18.25], swipe: [24.75, 26.5], sticker: 27.5, pick: [30, 31.25],
    accents: ['Teal', 'Green', 'Amber', 'Orange', 'Red', 'Pink', 'Purple', ''].map((a, i) => ({ a, b: 32 + i * 0.5 })),
    wall: 36, dark: 38,
    // pitch of every key, F minor pentatonic
    note: { '8': 72, '÷': 75, '2': 77, '(': 80, '+': 82, ')': 84, '1': 72, '3': 75, '9': 80, '0': 79, '−': 77, '%': 84, 'sin': 68, '×': 82, '^': 84, '=': 89 },
  };
})(globalThis);
