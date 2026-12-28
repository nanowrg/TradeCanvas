(() => {
  const header = document.getElementById('site-header');
  const navToggle = document.getElementById('nav-toggle');
  const siteNav = document.getElementById('site-nav');

  // Sticky header state
  const onScroll = () => {
    header.classList.toggle('is-scrolled', window.scrollY > 24);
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

  // Reveal on scroll + benchmark bar fill
  const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const reveals = document.querySelectorAll('.reveal');
  const bars = document.querySelectorAll('.bar-fill');

  const fillBars = () => {
    bars.forEach((bar) => {
      const target = bar.getAttribute('data-width');
      if (target) bar.style.width = target;
    });
  };

  if (prefersReduced || !('IntersectionObserver' in window)) {
    reveals.forEach((el) => el.classList.add('is-visible'));
    fillBars();
  } else {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            if (entry.target.id === 'speed-bars') fillBars();
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.16 }
    );
    reveals.forEach((el) => observer.observe(el));
  }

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

  // Growth projection switcher
  const growthData = {
    adopcion: {
      values: ['v1.0', 'v2.5', 'v3.3', 'v4.0', 'v5.0+'],
      heights: [22, 40, 62, 80, 96],
      caption:
        'Escenario ilustrativo de crecimiento de base de usuarios y comunidad open-source Android impulsado por actualizaciones automáticas desde GitHub Releases.'
    },
    proveedores: {
      values: ['4 APIs', '10 APIs', '18+ APIs', '25+ APIs', '35+ APIs'],
      heights: [18, 38, 60, 78, 94],
      caption:
        'Expansión proyectada de adaptadores directos de cripto, forex, acciones, futuros y endpoints REST personalizados.'
    },
    ecosistema: {
      values: ['Básico', 'Indicadores', 'Pine v6*', 'Plantillas', 'Marketplace'],
      heights: [20, 42, 64, 82, 95],
      caption:
        'Evolución del ecosistema técnico desde indicadores integrados hasta Pine Studio (*subconjunto v6) y compartición abierta de scripts y temas.'
    }
  };

  const growthTabs = document.querySelectorAll('.growth-tab');
  const growthCols = document.querySelectorAll('#growth-chart .growth-col');
  const growthCaption = document.getElementById('growth-caption');

  growthTabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      const key = tab.dataset.series;
      const series = growthData[key];
      if (!series) return;

      growthTabs.forEach((t) => {
        const active = t === tab;
        t.classList.toggle('is-active', active);
        t.setAttribute('aria-selected', String(active));
      });

      growthCols.forEach((col, i) => {
        const val = col.querySelector('[data-val]');
        const bar = col.querySelector('.growth-bar');
        if (val) val.textContent = series.values[i];
        if (bar) bar.style.height = `${series.heights[i]}%`;
      });

      if (growthCaption) growthCaption.textContent = series.caption;
    });
  });

  // Subtle hero parallax tilt on pointer move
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
