// Type Fight on a phone: injected at document start by GameShims.kt (the upstream HTML is not edited).
//
// 1. The game treats `(hover: none) and (pointer: coarse)` as "phone" and shows "This one needs a keyboard".
//    That one query is answered with `matches: false`, so the level menu shows and Play works.
// 2. The game only reads `keydown` on window. On-screen keyboards send keydown with key "Unidentified" and put
//    the real text in `input` events, so a hidden <input> receives the typing and each new character is
//    re-dispatched as a synthetic keydown with the right `key` (case and punctuation kept).
// 3. The hidden input is focused (inside the tap, so Android opens the keyboard) when a run starts or when the
//    player taps the screen during a run, and blurred when the run ends, so the end card isn't covered.
(() => {
  if (!/\/typing\.html$/.test(location.pathname)) return;

  const realMatchMedia = window.matchMedia.bind(window);
  window.matchMedia = (query) => {
    const q = String(query);
    if (/hover:\s*none/.test(q) && /pointer:\s*coarse/.test(q)) {
      const noop = () => {};
      return { matches: false, media: q, onchange: null, addListener: noop, removeListener: noop,
        addEventListener: noop, removeEventListener: noop, dispatchEvent: () => false };
    }
    return realMatchMedia(query);
  };

  const gameMode = () => {
    try { return mode; } catch (e) { return undefined; } // the game's top-level `let mode`
  };

  let input = null;
  let last = '';
  let composing = false;
  const realKeys = []; // printable keydowns the keyboard sent for real (some keyboards do), to avoid doubles

  function reset() {
    if (input) input.value = '';
    last = '';
  }

  function emit(ch) {
    const now = performance.now();
    const i = realKeys.findIndex((r) => r.key === ch && now - r.t < 500);
    if (i >= 0) { realKeys.splice(i, 1); return; }
    window.dispatchEvent(new KeyboardEvent('keydown', { key: ch, bubbles: true, cancelable: true }));
    window.dispatchEvent(new KeyboardEvent('keyup', { key: ch, bubbles: true, cancelable: true }));
  }

  function onInput() {
    const v = input.value;
    if (v.length > last.length && v.startsWith(last)) {
      for (const ch of v.slice(last.length)) emit(ch);
    }
    last = v;
    // Keyboards with word prediction keep composing one long "word"; clearing mid-composition is fine.
    if (v.length > (composing ? 48 : 24)) reset();
  }

  function ensureInput() {
    if (input) return input;
    input = document.createElement('input');
    input.type = 'text';
    input.setAttribute('aria-hidden', 'true');
    input.setAttribute('autocomplete', 'off');
    input.setAttribute('autocorrect', 'off');
    input.setAttribute('autocapitalize', 'off');
    input.setAttribute('spellcheck', 'false');
    input.setAttribute('enterkeyhint', 'done');
    input.style.cssText = 'position:fixed;left:0;bottom:0;width:1px;height:1px;opacity:0;border:0;padding:0;' +
      'font-size:16px;caret-color:transparent;pointer-events:none;z-index:-1;';
    input.addEventListener('input', onInput);
    input.addEventListener('compositionstart', () => { composing = true; });
    input.addEventListener('compositionend', () => { composing = false; if (input.value.length > 24) reset(); });
    input.addEventListener('blur', reset);
    document.body.appendChild(input);
    return input;
  }

  window.addEventListener('keydown', (e) => {
    if (e.isTrusted && e.target === input && e.key && e.key.length === 1) {
      realKeys.push({ key: e.key, t: performance.now() });
      if (realKeys.length > 16) realKeys.shift();
    }
  }, true);

  function focusForPlay() {
    if (gameMode() !== 'play') return;
    const el = ensureInput();
    // Re-focusing an already focused input doesn't reopen a keyboard the player swiped away; blur first.
    if (document.activeElement === el) el.blur();
    el.focus({ preventScroll: true });
  }

  // A bubbling listener runs after the game's own button handlers, so a Play/Again tap has already set mode = 'play'.
  window.addEventListener('click', focusForPlay);

  setInterval(() => {
    if (input && document.activeElement === input && gameMode() !== 'play') input.blur();
  }, 250);
})();
