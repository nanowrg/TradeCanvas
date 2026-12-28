(() => {
  const header = document.getElementById('site-header');
  const progressBar = document.getElementById('scroll-progress');
  const navToggle = document.getElementById('nav-toggle');
  const siteNav = document.getElementById('site-nav');

  // Sticky header & scroll progress bar
  const onScroll = () => {
    const y = window.scrollY;
    header.classList.toggle('is-scrolled', y > 24);
    if (progressBar) {
      const max = document.documentElement.scrollHeight - window.innerHeight;
      const pct = max > 0 ? Math.min(100, (y / max) * 100) : 0;
      progressBar.style.width = `${pct}%`;
    }
  };
  window.addEventListener('scroll', onScroll, { passive: true });
  onScroll();

  // Mobile nav toggle
  if (navToggle && siteNav) {
    navToggle.addEventListener('click', () => {
      const open = siteNav.classList.toggle('is-open');
      navToggle.setAttribute('aria-expanded', String(open));
    });
    siteNav.querySelectorAll('a').forEach((link) => {
      link.addEventListener('click', () => {
        siteNav.classList.remove('is-open');
        navToggle.setAttribute('aria-expanded', 'false');
      });
    });
  }

  const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Reveal on scroll + animated bars
  const fillBars = (container, selector) => {
    container.querySelectorAll(selector).forEach((bar) => {
      const target = bar.getAttribute('data-width');
      if (target) bar.style.width = target;
    });
  };

  const reveals = document.querySelectorAll('.reveal');
  if (prefersReduced || !('IntersectionObserver' in window)) {
    reveals.forEach((el) => el.classList.add('is-visible'));
    fillBars(document, '.bar-fill');
    fillBars(document, '.cost-fill');
  } else {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            if (entry.target.id === 'speed-bars') fillBars(entry.target, '.bar-fill');
            if (entry.target.id === 'cost-chart-card') fillBars(entry.target, '.cost-fill');
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.14 }
    );
    reveals.forEach((el) => observer.observe(el));
  }

  // Animated hero counters
  const counters = document.querySelectorAll('.counter');
  counters.forEach((el) => {
    const target = Number(el.dataset.target || 0);
    const prefix = el.dataset.prefix || '';
    const suffix = el.dataset.suffix || '';
    if (prefersReduced || target === 0) {
      el.textContent = `${prefix}${target}${suffix}`;
      return;
    }
    const start = performance.now();
    const duration = 900;
    const tick = (now) => {
      const p = Math.min(1, (now - start) / duration);
      const val = Math.round(target * (1 - Math.pow(1 - p, 3)));
      el.textContent = `${prefix}${val}${suffix}`;
      if (p < 1) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  });

  // Comparison table filter
  const filterButtons = document.querySelectorAll('.filter-btn');
  const comparisonRows = document.querySelectorAll('#comparison-body tr');
  filterButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      const filter = btn.dataset.filter;
      filterButtons.forEach((b) => {
        const active = b === btn;
        b.classList.toggle('is-active', active);
        b.setAttribute('aria-selected', String(active));
      });
      comparisonRows.forEach((row) => {
        const show = filter === 'all' || row.dataset.category === filter;
        row.classList.toggle('is-hidden', !show);
      });
    });
  });

  // Interactive Android app preview tabs
  const previewTabs = document.querySelectorAll('.preview-tab');
  const screenPanes = document.querySelectorAll('.screen-pane');
  previewTabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      const key = tab.dataset.tab;
      previewTabs.forEach((t) => {
        const active = t === tab;
        t.classList.toggle('is-active', active);
        t.setAttribute('aria-selected', String(active));
      });
      screenPanes.forEach((pane) => {
        pane.classList.toggle('is-active', pane.dataset.pane === key);
      });
    });
  });

  // Interactive SVG candlestick demo chart
  const svg = document.getElementById('interactive-chart');
  const toggleMa = document.getElementById('toggle-ma');
  const toggleVol = document.getElementById('toggle-vol');
  let showMa = true;
  let showVol = true;

  const candles = [
    { o: 92400, h: 92950, l: 92100, c: 92780, v: 32 },
    { o: 92780, h: 93120, l: 92500, c: 92610, v: 26 },
    { o: 92610, h: 93350, l: 92480, c: 93180, v: 41 },
    { o: 93180, h: 93440, l: 92890, c: 92960, v: 28 },
    { o: 92960, h: 93620, l: 92850, c: 93490, v: 48 },
    { o: 93490, h: 93950, l: 93320, c: 93810, v: 54 },
    { o: 93810, h: 94020, l: 93210, c: 93390, v: 39 },
    { o: 93390, h: 93780, l: 93150, c: 93650, v: 33 },
    { o: 93650, h: 94210, l: 93580, c: 94080, v: 62 },
    { o: 94080, h: 94390, l: 93720, c: 93890, v: 44 },
    { o: 93890, h: 94550, l: 93820, c: 94420, v: 58 },
    { o: 94420, h: 94710, l: 94050, c: 94280, v: 47 }
  ];

  const renderChart = () => {
    if (!svg) return;
    const minP = 91950;
    const maxP = 94850;
    const yOf = (p) => 170 - ((p - minP) / (maxP - minP)) * 145;
    const step = 32;
    const startX = 28;
    const parts = [];

    // Subtle grid lines
    for (let i = 0; i < 4; i++) {
      const y = 30 + i * 45;
      parts.push(`<line x1="12" y1="${y}" x2="408" y2="${y}" stroke="rgba(255,255,255,0.06)" stroke-width="1"/>`);
    }

    // Volume bars
    if (showVol) {
      candles.forEach((d, i) => {
        const x = startX + i * step;
        const h = d.v * 0.65;
        const col = d.c >= d.o ? 'rgba(16,185,129,0.28)' : 'rgba(244,63,94,0.28)';
        parts.push(`<rect x="${x - 8}" y="${210 - h}" width="16" height="${h}" rx="2" fill="${col}"/>`);
      });
    }

    // Candlesticks
    candles.forEach((d, i) => {
      const x = startX + i * step;
      const bull = d.c >= d.o;
      const col = bull ? '#10b981' : '#f43f5e';
      const yTop = yOf(Math.max(d.o, d.c));
      const yBot = yOf(Math.min(d.o, d.c));
      parts.push(`<line x1="${x}" y1="${yOf(d.h)}" x2="${x}" y2="${yOf(d.l)}" stroke="${col}" stroke-width="2"/>`);
      parts.push(`<rect x="${x - 7}" y="${yTop}" width="14" height="${Math.max(4, yBot - yTop)}" rx="2" fill="${col}"/>`);
    });

    // EMA line
    if (showMa) {
      const pts = candles
        .map((d, i) => `${startX + i * step},${yOf((d.o + d.c) / 2 - 120).toFixed(1)}`)
        .join(' ');
      parts.push(`<polyline fill="none" stroke="#06b6d4" stroke-width="2.2" points="${pts}"/>`);
    }

    svg.innerHTML = parts.join('');
  };

  if (toggleMa) {
    toggleMa.addEventListener('click', () => {
      showMa = !showMa;
      toggleMa.classList.toggle('is-on', showMa);
      renderChart();
    });
  }
  if (toggleVol) {
    toggleVol.addEventListener('click', () => {
      showVol = !showVol;
      toggleVol.classList.toggle('is-on', showVol);
      renderChart();
    });
  }
  renderChart();

  // Subtle hero parallax tilt
  const heroVisual = document.getElementById('hero-visual');
  const heroFrame = heroVisual?.querySelector('.hero-media-frame');
  if (heroVisual && heroFrame && !prefersReduced && window.matchMedia('(pointer: fine)').matches) {
    heroVisual.addEventListener('mousemove', (e) => {
      const rect = heroVisual.getBoundingClientRect();
      const x = (e.clientX - rect.left) / rect.width - 0.5;
      const y = (e.clientY - rect.top) / rect.height - 0.5;
      heroFrame.style.transform = `perspective(1000px) rotateY(${x * 5}deg) rotateX(${y * -4}deg)`;
    });
    heroVisual.addEventListener('mouseleave', () => {
      heroFrame.style.transform = 'perspective(1000px) rotateY(0deg) rotateX(0deg)';
    });
  }
})();
