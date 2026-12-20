// Przesunięcie dźwięku względem obrazu (telefon: Settings > YouTube video > Audio delay).
// Ten plik działa w świecie strony (world: MAIN) i rusza przed skryptami YouTube.
// Wartość w milisekundach przychodzi z content.js zdarzeniem "tubeauto-audio".
//   plus  = dźwięk później: węzeł opóźniający Web Audio, zmiana od razu
//   minus = dźwięk wcześniej: ścieżka dźwiękowa trafia do odtwarzacza z przesuniętym
//           czasem; YouTube widzi czasy bez przesunięcia. Zmiana = ponowne wczytanie filmu
//           w tym samym miejscu.
//   0     = bez ingerencji
(() => {
  if (!window.MediaSource || !window.SourceBuffer) return;
  const MAX_S = 3;
  const RELOAD_DELAY_MS = 1500;
  let delayMs = 0;
  const log = (text) => document.dispatchEvent(new CustomEvent("tubeauto-log", { detail: "dźwięk: " + text }));
  const wantedShift = () => Math.min(0, delayMs) / 1000;

  // --- minus: przesunięcie czasu ścieżki dźwiękowej ---

  const sb = SourceBuffer.prototype;
  const prop = (name) => Object.getOwnPropertyDescriptor(sb, name);
  const offsetProp = prop("timestampOffset");
  const bufferedProp = prop("buffered");
  const nativeAppend = sb.appendBuffer;
  const nativeRemove = sb.remove;
  const nativeAdd = MediaSource.prototype.addSourceBuffer;
  // bufor dźwięku -> { shift: przesunięcie w sekundach (<= 0), offset: wartość ustawiona przez YouTube }
  const audio = new WeakMap();
  let lastAudio = null;

  MediaSource.prototype.addSourceBuffer = function (type) {
    const buffer = nativeAdd.apply(this, arguments);
    if (/^audio\//i.test(String(type))) {
      const state = { shift: 0, offset: offsetProp.get.call(buffer) };
      audio.set(buffer, state);
      lastAudio = state;
    }
    return buffer;
  };

  sb.appendBuffer = function () {
    const s = audio.get(this);
    if (s && s.shift !== wantedShift() && !this.updating) {
      try {
        // Tylko pusty bufor: inaczej w jednym filmie byłyby dwa różne przesunięcia
        if (bufferedProp.get.call(this).length === 0) {
          const shift = wantedShift();
          offsetProp.set.call(this, s.offset + shift);
          s.shift = shift;
          log(`ścieżka przesunięta o ${shift} s`);
        }
      } catch (e) {
        // Środek fragmentu albo bufor odłączony: następna próba przy kolejnym fragmencie
      }
    }
    return nativeAppend.apply(this, arguments);
  };

  Object.defineProperty(sb, "timestampOffset", {
    ...offsetProp,
    get() {
      const s = audio.get(this);
      return s ? s.offset : offsetProp.get.call(this);
    },
    set(value) {
      const s = audio.get(this);
      if (!s) {
        offsetProp.set.call(this, value);
        return;
      }
      offsetProp.set.call(this, Number(value) + s.shift);
      s.offset = Number(value);
    },
  });

  Object.defineProperty(sb, "buffered", {
    ...bufferedProp,
    get() {
      const real = bufferedProp.get.call(this);
      const s = audio.get(this);
      if (!s || !s.shift || !real.length) return real;
      const ranges = [];
      for (let i = 0; i < real.length; i++) {
        const start = real.start(i);
        // Początek filmu: pierwsze sekundy dźwięku są ucięte celowo, YouTube ma widzieć komplet
        ranges.push([start < 0.1 ? 0 : start - s.shift, real.end(i) - s.shift]);
      }
      const at = (i, side) => {
        if (!ranges[i]) throw new DOMException("Index out of range", "IndexSizeError");
        return ranges[i][side];
      };
      return Object.create(TimeRanges.prototype, {
        length: { value: ranges.length },
        start: { value: (i) => at(i, 0) },
        end: { value: (i) => at(i, 1) },
      });
    },
  });

  sb.remove = function (start, end) {
    const s = audio.get(this);
    if (!s || !s.shift || !(end > start)) return nativeRemove.apply(this, arguments);
    const from = Math.max(0, start + s.shift);
    return nativeRemove.call(this, from, Math.max(from + 0.001, end + s.shift));
  };

  // --- plus: opóźnienie przez Web Audio ---

  let ctx = null;
  const graphs = new WeakMap(); // video -> { source, delay }

  const newDelay = () => {
    const d = ctx.createDelay(MAX_S + 0.1);
    d.delayTime.value = Math.max(0, delayMs) / 1000;
    d.connect(ctx.destination);
    return d;
  };

  function attach(video) {
    // Dźwięk z obcego adresu Web Audio by wyciszyło; YouTube podaje film jako blob:
    if (graphs.has(video) || video.paused || !String(video.currentSrc).startsWith("blob:")) return;
    if (!ctx) ctx = new AudioContext();
    // Podłączenie do uśpionego kontekstu dałoby ciszę, więc czekamy, aż ruszy
    if (ctx.state !== "running") {
      ctx.resume().catch(() => {});
      return;
    }
    const g = { source: ctx.createMediaElementSource(video), delay: newDelay() };
    g.source.connect(g.delay);
    graphs.set(video, g);
    // Pauza zatrzymuje też dźwięk czekający w opóźnieniu
    video.addEventListener("pause", () => ctx.suspend().catch(() => {}));
    for (const name of ["play", "playing"]) {
      video.addEventListener(name, () => ctx.resume().catch(() => {}));
    }
    // Po przewinięciu nie odtwarzamy resztki dźwięku ze starego miejsca
    video.addEventListener("seeking", () => {
      g.source.disconnect();
      g.delay.disconnect();
      g.delay = newDelay();
      g.source.connect(g.delay);
    });
    log(`opóźnienie włączone, ${delayMs} ms`);
  }

  function updateDelay() {
    const video = document.querySelector("video");
    if (!video) return;
    const g = graphs.get(video);
    if (g) g.delay.delayTime.value = Math.max(0, delayMs) / 1000;
    else if (delayMs > 0) attach(video);
  }

  // --- zmiana ustawienia ---

  let reloadTimer = 0;

  function reloadVideo() {
    if (!lastAudio || lastAudio.shift === wantedShift()) return;
    const id = new URLSearchParams(location.search).get("v");
    const player = document.getElementById("movie_player");
    const video = document.querySelector("video");
    if (!id || !video || !player || typeof player.loadVideoById !== "function") return;
    log(`ponowne wczytanie filmu od ${video.currentTime.toFixed(1)} s`);
    player.loadVideoById(id, video.currentTime);
  }

  document.addEventListener("tubeauto-audio", (e) => {
    const ms = Number(e.detail);
    if (!Number.isFinite(ms)) return;
    delayMs = Math.max(-MAX_S * 1000, Math.min(MAX_S * 1000, ms));
    log(`ustawienie ${delayMs} ms`);
    updateDelay();
    clearTimeout(reloadTimer);
    reloadTimer = setTimeout(reloadVideo, RELOAD_DELAY_MS);
  });

  // Nowy film może mieć nowy element <video>, a kontekst dźwięku czeka na dotknięcie ekranu
  setInterval(() => {
    if (delayMs > 0) updateDelay();
  }, 500);
})();
