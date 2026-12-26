// One beat grid for picture and sound. All times are in beats, counted from the first frame.
// At 150 BPM a beat is exactly 24 frames.
(function (g) {
  const BPM = 150, BEATS = 84, FPS = 60;
  // [beat, key, text, result]: output of the app's own handleClick() and getResult(), one key press at a time.
  const T = rows => rows.map(([b, key, text, result]) => ({ b, key, text, result }));
  const missed = T([[44.5, '2', '2', ''], [45, '(', '2×(', '2'], [45.5, '3', '2×(3', '6'], [45.75, '+', '2×(3+', '6'], [46, '4', '2×(3+4', '14']]);
  const wrong = T([[48.5, '8', '8', ''], [49, '+', '8+', '8'], [49.5, '×', '8×', '8'], [50, '4', '8×4', '32']]);
  const open = T([[52.5, '5', '5', ''], [52.75, '×', '5×', '5'], [53, '(', '5×(', '5'], [53.25, '8', '5×(8', '40'], [53.5, '+', '5×(8+', '40'], [54, '2', '5×(8+2', '50']]);
  const typo = T([[16, '', '17×24', '408'], [18, 'del', '1×24', '24'], [18.5, '9', '19×24', '456']]);
  const science = T([[21.5, '5', '5', ''], [21.75, '!', '5!', '120'], [22, '+', '5!+', '120'], [22.5, '√', '5!+√', '120'], [22.75, '4', '5!+√4', '122'], [23, '9', '5!+√49', '127']]);
  g.TL = {
    BPM, BEATS, FPS, beat: 60 / BPM, dur: BEATS * 60 / BPM,
    oops: .4, bracket: 4, fourteen: 5.5,
    update: 8, wipe: [12, 12.7], icon: 13.6,
    typo, tapAt: 17.25, pull: [20.4, 21.35], science, swipe: [24.4, 25.4], pick: 26.4, back: [26.5, 27.2],
    custom: 28, tiles: 28.3,
    // Digit grouping and decimal separator, with the subtitles that both settings show for them
    styles: [
      [28, '1,234,567.89', '1,234,567.89', 'Point (1,234.56)'],
      [29.25, '1’234’567.89', '1’234’567.89', 'Point (1’234.56)'],
      [30.25, '1\u00a0234\u00a0567.89', '1\u00a0234\u00a0567.89', 'Point (1\u00a0234.56)'],
      [31.25, '1\u00a0234\u00a0567,89', '1\u00a0234\u00a0567,89', 'Comma (1\u00a0234,56)'],
      [32.25, '', '1,234,567.89', 'Point (1,234.56)']],
    live: [
      [29.25, 'sep', '', '1’234’567.89'], [30.25, 'sep', '', '1\u00a0234\u00a0567.89'], [31.25, 'dec', '', '1\u00a0234\u00a0567,89'],
      [32.25, 'fmt', '3÷8', '0.375', 'Normal'], [33, 'fmt', '3÷8', '3.75E-1', 'Scientific'], [33.75, 'fmt', '3÷8', '375E-3', 'Engineering'], [34.5, 'fmt', '3÷8', '3/8', 'Fraction']],
    // The six accents that are new since 3.3, then back to the default
    colors: 36, accents: ['Teal', 'Olive', 'Amber', 'Orange', 'Magenta', 'Mono', ''].map((a, i) => ({ a, b: 36 + i * .5 })), dark: 37.5,
    picker: ['', 'Teal', 'Green', 'Olive', 'Amber', 'Orange', 'Red', 'Pink', 'Magenta', 'Purple', 'Grey', 'Mono'],
    title: 40,
    smart: [{ from: 44, q: 'Missed the ×?', keys: missed, fix: 45.6, wrong: 45 }, { from: 48, q: 'Wrong key?', keys: wrong, fix: 49.7, wrong: 49 }, { from: 52, q: 'Open bracket?', keys: open, fix: 54.25, wrong: 53 }],
    versus: 56, rounds: [
      { b: 56, them: '5×(3+2', us: '5×(3+2', bad: 'Error', good: '25', step: .2 },
      { b: 60, them: '2+2×2', us: '2+2×2', bad: '8', good: '6', step: .2 },
      { b: 64, them: '$1,299 x 3', us: '1,299×3', bad: 'Error', good: '3,897', paste: 1 }],
    lose: 1.75, win: 2.25, fall: 67.2,
    // The rest of the app: [what the key shows, text]
    plus: 68, extras: [['=', 'Live results'], ['MR', 'Memory keys'], ['RAD', 'Degrees or radians'], ['.00', 'Up to 10 decimals'], ['Copy', 'Copy and paste'], ['brightness', 'Light and dark'], ['palette', 'Wallpaper colors'], ['trash', 'Auto-delete history']].map(([k, text], i) => ({ k, text, b: 69 + i * .625 })),
    outro: 76, squiggle: 78.25, correct: 79, cta: 80,
    // Pitch of every key, in D♭ major
    note: { '0': 68, '1': 70, '2': 73, '3': 75, '4': 77, '5': 73, '8': 80, '9': 82, '7': 78, '+': 77, '×': 80, '(': 82, '√': 85, '!': 87, del: 65 },
  };
})(globalThis);
