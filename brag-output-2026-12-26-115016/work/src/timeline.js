// One beat grid for picture and sound. All times are in beats, counted from the first frame.
// At 150 BPM a beat is exactly 24 frames.
(function (g) {
  const BPM = 150, BEATS = 68, FPS = 60;
  // [beat, key, text, result]: output of the app's own handleClick() and getResult(), one key press at a time.
  const T = rows => rows.map(([b, key, text, result]) => ({ b, key, text, result }));
  const missed = T([[12.5, '2', '2', ''], [13, '(', '2×(', '2'], [13.5, '3', '2×(3', '6'], [13.75, '+', '2×(3+', '6'], [14, '4', '2×(3+4', '14']]);
  const wrong = T([[16.5, '8', '8', ''], [17, '+', '8+', '8'], [17.5, '×', '8×', '8'], [18, '4', '8×4', '32']]);
  const open = T([[20.5, '5', '5', ''], [20.75, '×', '5×', '5'], [21, '(', '5×(', '5'], [21.25, '8', '5×(8', '40'], [21.5, '+', '5×(8+', '40'], [22, '2', '5×(8+2', '50']]);
  const typo = T([[36, '', '17×24', '408'], [38, 'del', '1×24', '24'], [38.5, '9', '19×24', '456']]);
  const science = T([[41.5, '5', '5', ''], [41.75, '!', '5!', '120'], [42, '+', '5!+', '120'], [42.5, '√', '5!+√', '120'], [42.75, '4', '5!+√4', '122'], [43, '9', '5!+√49', '127']]);
  const ACC = ['Teal', 'Green', 'Olive', 'Amber', 'Orange', 'Red', 'Pink', 'Magenta', 'Purple', 'Grey', 'Mono', ''];
  g.TL = {
    BPM, BEATS, FPS, beat: 60 / BPM, dur: BEATS * 60 / BPM,
    oops: .4, bracket: 4, fourteen: 5.5, title: 8,
    smart: [{ from: 12, q: 'Missed the ×?', keys: missed, fix: 13.6, wrong: 13 }, { from: 16, q: 'Wrong key?', keys: wrong, fix: 17.7, wrong: 17 }, { from: 20, q: 'Open bracket?', keys: open, fix: 22.25, wrong: 21 }],
    versus: 24, rounds: [
      { b: 24, them: '5×(3+2', us: '5×(3+2', bad: 'Error', good: '25', step: .2 },
      { b: 28, them: '2+2×2', us: '2+2×2', bad: '8', good: '6', step: .2 },
      { b: 32, them: '$1,299 x 3', us: '1,299×3', bad: 'Error', good: '3,897', paste: 1 }],
    lose: 1.75, win: 2.25, fall: 35.2,
    typo, tapAt: 37.25, pull: [40.4, 41.35], science, swipe: [44.4, 45.4], pick: 46.4, back: [46.5, 47.2],
    custom: 48,
    // Digit grouping and decimal separator, with the subtitles that both settings show for them
    styles: [
      [48, '1,234,567.89', '1,234,567.89', 'Point (1,234.56)'],
      [49, '12,34,567.89', '12,34,567.89 (Indian)', 'Point (1,234.56)'],
      [49.75, '1’234’567.89', '1’234’567.89', 'Point (1’234.56)'],
      [50.5, '1\u00a0234\u00a0567.89', '1\u00a0234\u00a0567.89', 'Point (1\u00a0234.56)'],
      [51.25, '1\u00a0234\u00a0567,89', '1\u00a0234\u00a0567,89', 'Comma (1\u00a0234,56)'],
      [52, '', '1,234,567.89', 'Point (1,234.56)']],
    live: [
      [49, 'sep', '', '12,34,567.89'], [49.75, 'sep', '', '1’234’567.89'], [50.5, 'sep', '', '1\u00a0234\u00a0567.89'], [51.25, 'dec', '', '1\u00a0234\u00a0567,89'],
      [52, 'fmt', '3÷8', '0.375', 'Normal'], [52.5, 'fmt', '3÷8', '3.75E-1', 'Scientific'], [53, 'fmt', '3÷8', '3/8', 'Fraction'],
      [54, 'pre', '22÷7', '3.14', '2'], [54.5, 'pre', '22÷7', '3.142857', '6'], [55, 'pre', '22÷7', '3.1428571429', '10']],
    accents: ACC.map((a, i) => ({ a, b: 56 + i * .25 })), dark: 57.5, tiles: 48.3,
    outro: 60, squiggle: 62.25, correct: 63, cta: 64,
    // Pitch of every key, in D♭ major
    note: { '0': 68, '1': 70, '2': 73, '3': 75, '4': 77, '5': 73, '8': 80, '9': 82, '7': 78, '+': 77, '×': 80, '(': 82, '√': 85, '!': 87, del: 65 },
  };
})(globalThis);
