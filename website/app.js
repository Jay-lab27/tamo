(() => {
  const RECIPIENT = 'bitdevwork@gmail.com';
  const FORM_ACTION = `https://formsubmit.co/ajax/${RECIPIENT}`;
  const MAX_BYTES = 5 * 1024 * 1024;
  const ALLOWED_EXT = /\.(png|jpe?g|webp|pdf|txt|log)$/i;
  const COOLDOWN_MS = 10000;

  // Exact TamarawPixels from shared/.../Components.kt (18x13 + muzzle row 14)
  const TAMARAW_PIXELS = [
    '##..............##',
    '.##............##.',
    '..###........###..',
    '...############...',
    '....##########....',
    '...############...',
    '..##############..',
    '..##..######..##..',
    '......######......',
    '.....########.....',
    '......######......',
    '.......####.......',
    '.......####.......',
  ];

  const root = document.documentElement;
  const themeBtn = document.getElementById('themeToggle');
  const form = document.getElementById('feedbackForm');
  const banner = document.getElementById('statusBanner');
  const chips = document.querySelectorAll('#categoryChips .chip-btn');
  const categoryInput = document.getElementById('categoryInput');
  const subjectPreview = document.getElementById('subjectPreview');
  const areaEl = document.getElementById('appArea');
  const versionEl = document.getElementById('appVersion');
  const messageEl = document.getElementById('messageInput');
  const deviceEl = document.getElementById('deviceInput');
  const replyEl = document.getElementById('replyEmail');
  const fileEl = document.getElementById('attachmentInput');
  const submitBtn = document.getElementById('submitBtn');
  const mailtoBtn = document.getElementById('mailtoFallbackBtn');
  const copyBtn = document.getElementById('copyFeedbackBtn');
  const detectBtn = document.getElementById('detectDeviceBtn');
  const copyGcashBtn = document.getElementById('copyGcashBtn');
  const gcashStatusEl = document.getElementById('gcashCopyStatus');
  const gcashNumberEl = document.getElementById('gcashNumber');
  const qrModal = document.getElementById('qrModal');
  const openQrBtn = document.getElementById('openQrModalBtn');
  const closeQrBtn = document.getElementById('closeQrModalBtn');
  const closeQrDoneBtn = document.getElementById('closeQrDoneBtn');

  copyGcashBtn?.addEventListener('click', async () => {
    const num = (gcashNumberEl?.textContent || '09318413849').trim();
    try {
      await navigator.clipboard.writeText(num);
      if (gcashStatusEl) gcashStatusEl.textContent = `Copied GCash number: ${num}`;
    } catch {
      if (gcashStatusEl) gcashStatusEl.textContent = `GCash: ${num}`;
    }
  });

  openQrBtn?.addEventListener('click', () => {
    if (qrModal && typeof qrModal.showModal === 'function') {
      qrModal.showModal();
    }
  });

  closeQrBtn?.addEventListener('click', () => qrModal?.close());
  closeQrDoneBtn?.addEventListener('click', () => qrModal?.close());
  qrModal?.addEventListener('click', (ev) => {
    if (ev.target === qrModal) qrModal.close();
  });

  let lastSentAt = 0;

  function drawTamarawMarks() {
    const isLight = root.getAttribute('data-theme') === 'light';
    const ink = isLight ? '#0e0e10' : '#f5f5f7';
    const inactiveInk = isLight ? 'rgba(14,14,16,0.16)' : 'rgba(245,245,247,0.16)';
    const signal = '#d71921';

    const brandCanvas = document.getElementById('brandMarkCanvas');
    if (brandCanvas && brandCanvas.getContext) {
      const ctx = brandCanvas.getContext('2d');
      const u = Math.min(brandCanvas.width / 18, brandCanvas.height / 15);
      const left = (brandCanvas.width - 18 * u) / 2;
      ctx.clearRect(0, 0, brandCanvas.width, brandCanvas.height);
      ctx.fillStyle = ink;
      TAMARAW_PIXELS.forEach((row, y) => {
        for (let x = 0; x < row.length; x++) {
          if (row[x] === '#') ctx.fillRect(left + x * u, y * u, u + 0.15, u + 0.15);
        }
      });
      ctx.fillStyle = signal;
      ctx.fillRect(left + 8 * u, 14 * u, 2 * u, u);
    }

    const matrixCanvas = document.getElementById('heroMatrixCanvas');
    if (matrixCanvas && matrixCanvas.getContext) {
      const ctx = matrixCanvas.getContext('2d');
      const cols = 28;
      const rows = 19;
      const pitch = Math.min(matrixCanvas.width / cols, matrixCanvas.height / rows);
      const left = (matrixCanvas.width - (cols - 1) * pitch) / 2;
      const top = (matrixCanvas.height - (rows - 1) * pitch) / 2;
      const markLeft = Math.floor((cols - 18) / 2);
      const markTop = Math.floor((rows - 15) / 2);

      ctx.clearRect(0, 0, matrixCanvas.width, matrixCanvas.height);
      for (let r = 0; r < rows; r++) {
        const maskRow = TAMARAW_PIXELS[r - markTop];
        for (let c = 0; c < cols; c++) {
          const mc = c - markLeft;
          const isMuzzle = r === markTop + 14 && (mc === 8 || mc === 9);
          const isLit = maskRow && maskRow[mc] === '#';
          ctx.fillStyle = isMuzzle ? signal : isLit ? ink : inactiveInk;
          const rad = pitch * (isLit || isMuzzle ? 0.36 : 0.12);
          ctx.beginPath();
          ctx.arc(left + c * pitch, top + r * pitch, rad, 0, Math.PI * 2);
          ctx.fill();
        }
      }
    }
  }

  function applyTheme(theme) {
    root.setAttribute('data-theme', theme);
    if (themeBtn) themeBtn.textContent = theme === 'dark' ? 'Light' : 'Dark';
    drawTamarawMarks();
  }

  const savedTheme = localStorage.getItem('tamo-web-theme');
  applyTheme(savedTheme === 'light' ? 'light' : 'dark');

  themeBtn?.addEventListener('click', () => {
    const next = root.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
    localStorage.setItem('tamo-web-theme', next);
    applyTheme(next);
  });

  function showBanner(kind, text, showEmailFallback = false) {
    if (!banner) return;
    banner.className = `status-banner show ${kind}`;
    banner.textContent = '';

    const msgSpan = document.createElement('span');
    msgSpan.textContent = text;
    banner.appendChild(msgSpan);

    if (showEmailFallback) {
      const actions = document.createElement('div');
      actions.className = 'banner-actions';

      const mailBtn = document.createElement('button');
      mailBtn.type = 'button';
      mailBtn.className = 'btn btn-primary';
      mailBtn.textContent = 'Open email app';
      mailBtn.addEventListener('click', () => mailtoBtn?.click());

      const copyFallbackBtn = document.createElement('button');
      copyFallbackBtn.type = 'button';
      copyFallbackBtn.className = 'btn btn-secondary';
      copyFallbackBtn.textContent = 'Copy feedback';
      copyFallbackBtn.addEventListener('click', () => copyBtn?.click());

      actions.appendChild(mailBtn);
      actions.appendChild(copyFallbackBtn);
      banner.appendChild(actions);
    }
  }

  function updateSubject() {
    const cat = categoryInput?.value || 'Design';
    if (subjectPreview) {
      subjectPreview.textContent = `Subject format: [TAMO FEEDBACK] ${cat}`;
    }
  }

  chips.forEach((btn) => {
    btn.addEventListener('click', () => {
      chips.forEach((b) => b.setAttribute('aria-pressed', 'false'));
      btn.setAttribute('aria-pressed', 'true');
      if (categoryInput) categoryInput.value = btn.dataset.cat || 'Design';
      updateSubject();
    });
  });

  detectBtn?.addEventListener('click', () => {
    if (!deviceEl) return;
    const ua = navigator.userAgent || '';
    const plat = navigator.platform || 'Unknown';
    deviceEl.value = `${plat} · ${ua.slice(0, 150)}`.trim();
  });

  function composeText() {
    const cat = categoryInput?.value || 'Design';
    const area = areaEl?.value || 'TAMO';
    const ver = versionEl?.value || '0.12.0 (14)';
    const dev = deviceEl?.value.trim();
    const reply = replyEl?.value.trim();
    const msg = messageEl?.value.trim() || '';
    return [
      msg,
      '',
      '---',
      `App: TAMO ${ver} (dev.jwyet.tamo)`,
      `Category: ${cat}`,
      `Area: ${area}`,
      dev ? `Device: ${dev}` : null,
      reply ? `Reply email: ${reply}` : null,
    ].filter((line) => line !== null).join('\n');
  }

  mailtoBtn?.addEventListener('click', () => {
    const cat = categoryInput?.value || 'Design';
    const subj = encodeURIComponent(`[TAMO FEEDBACK] ${cat}`);
    const body = encodeURIComponent(composeText());
    window.location.href = `mailto:${RECIPIENT}?subject=${subj}&body=${body}`;
  });

  copyBtn?.addEventListener('click', async () => {
    const cat = categoryInput?.value || 'Design';
    const summary = `[TAMO FEEDBACK] ${cat}\nTo: ${RECIPIENT}\n\n${composeText()}`;
    try {
      await navigator.clipboard.writeText(summary);
      showBanner('ok', 'Feedback copied to clipboard.');
    } catch {
      showBanner('err', 'Clipboard access failed — please copy manually or use Open email app.');
    }
  });

  form?.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const honey = form.querySelector('input[name="_honey"]')?.value || '';
    if (honey) return;

    const now = Date.now();
    if (now - lastSentAt < COOLDOWN_MS) {
      showBanner('err', 'Please wait a few seconds before sending another submission.');
      return;
    }

    const msg = (messageEl?.value || '').trim();
    if (msg.length < 8) {
      showBanner('err', 'Please write at least 8 characters describing your feedback.');
      messageEl?.focus();
      return;
    }

    const reply = (replyEl?.value || '').trim();
    if (reply && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(reply)) {
      showBanner('err', 'Please enter a valid reply email address or leave it blank.');
      replyEl?.focus();
      return;
    }

    const file = fileEl?.files?.[0];
    if (file) {
      if (file.size > MAX_BYTES) {
        showBanner('err', 'Attachment exceeds 5 MB limit.');
        return;
      }
      if (!ALLOWED_EXT.test(file.name)) {
        showBanner('err', 'Allowed attachments: PNG, JPG, WebP, PDF, TXT, or LOG.');
        return;
      }
    }

    const cat = categoryInput?.value || 'Design';
    const areaVal = areaEl?.value || 'TAMO';
    const versionVal = versionEl?.value || '0.12.0 (14)';
    const deviceVal = deviceEl?.value.trim() || '';
    const fields = {
      _subject: `[TAMO FEEDBACK] ${cat}`,
      _template: 'table',
      _captcha: 'false',
      Category: cat,
      'App Area': areaVal,
      Version: versionVal,
      Message: msg,
    };
    if (deviceVal) fields.Device = deviceVal;
    if (reply) {
      fields.email = reply;
      fields['Reply Email'] = reply;
    }

    if (submitBtn) {
      submitBtn.disabled = true;
      submitBtn.textContent = 'Sending...';
    }

    try {
      let res;
      if (file) {
        const fd = new FormData();
        Object.entries(fields).forEach(([k, v]) => fd.append(k, v));
        fd.append('attachment', file);
        res = await fetch(FORM_ACTION, {
          method: 'POST',
          headers: { Accept: 'application/json' },
          body: fd,
        });
      } else {
        res = await fetch(FORM_ACTION, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Accept: 'application/json',
          },
          body: JSON.stringify(fields),
        });
      }
      const raw = await res.text();
      let data = {};
      try {
        data = JSON.parse(raw);
      } catch {
        data = {};
      }
      const okFlag = res.ok && (data.success === true || data.success === 'true');
      if (okFlag) {
        lastSentAt = Date.now();
        form.reset();
        if (categoryInput) categoryInput.value = cat;
        updateSubject();
        showBanner('ok', `Feedback sent to ${RECIPIENT}. Thank you for helping shape TAMO.`);
      } else {
        const msgText = String(data.message || raw.replace(/<[^>]+>/g, ' ').trim() || `HTTP ${res.status}`);
        if (/activat/i.test(msgText)) {
          showBanner(
            'err',
            `One-time inbox activation needed: open bitdevwork@gmail.com and click "Activate Form" once to enable web submissions. Meanwhile, use "Open email app" or "Copy feedback" below.`,
            true
          );
        } else {
          showBanner(
            'err',
            `Could not submit via web relay (${msgText}). Use "Open email app" or "Copy feedback" below to email ${RECIPIENT}.`,
            true
          );
        }
      }
    } catch {
      showBanner(
        'err',
        `Web form relay blocked or offline. Use "Open email app" or "Copy feedback" below to send directly to ${RECIPIENT}.`,
        true
      );
    } finally {
      if (submitBtn) {
        submitBtn.disabled = false;
        submitBtn.textContent = 'Send feedback';
      }
    }
  });

  // Tarsi-inspired continuous infinite marquee + Blur-Rise scroll reveals + Lightbox
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const showcaseMarquee = document.getElementById('showcaseMarquee');
  const showcaseTrack = document.getElementById('showcaseTrack');
  const showcasePauseBtn = document.getElementById('showcasePauseBtn');
  const primaryShotCards = showcaseTrack
    ? Array.from(showcaseTrack.querySelectorAll('.showcase-card[data-shot-src]'))
    : [];
  const shotModal = document.getElementById('shotModal');
  const shotModalImg = document.getElementById('shotModalImg');
  const shotModalTitle = document.getElementById('shotModalTitle');
  const shotModalSub = document.getElementById('shotModalSub');
  const closeShotModalBtn = document.getElementById('closeShotModalBtn');
  const shotModalPrev = document.getElementById('shotModalPrev');
  const shotModalNext = document.getElementById('shotModalNext');
  let activeShotIndex = 0;
  let userPausedMarquee = false;

  function showShot(index) {
    if (!primaryShotCards.length || !shotModal) return;
    activeShotIndex = (index + primaryShotCards.length) % primaryShotCards.length;
    const card = primaryShotCards[activeShotIndex];
    if (shotModalImg) {
      shotModalImg.src = card.getAttribute('data-shot-src') || '';
      shotModalImg.alt = card.getAttribute('data-shot-title') || 'TAMO app screen';
    }
    if (shotModalTitle) shotModalTitle.textContent = card.getAttribute('data-shot-title') || 'App Preview';
    if (shotModalSub) shotModalSub.textContent = card.getAttribute('data-shot-sub') || '';
    if (showcaseMarquee) showcaseMarquee.classList.add('is-paused');
    if (!shotModal.open) shotModal.showModal();
  }

  function closeShotDialog() {
    if (shotModal && shotModal.open) shotModal.close();
    if (showcaseMarquee && !userPausedMarquee) showcaseMarquee.classList.remove('is-paused');
  }

  primaryShotCards.forEach((card, idx) => {
    card.addEventListener('click', () => showShot(idx));
  });

  if (showcaseMarquee && showcaseTrack && !reducedMotion) {
    const clone = showcaseTrack.cloneNode(true);
    clone.removeAttribute('id');
    clone.setAttribute('aria-hidden', 'true');
    clone.querySelectorAll('button').forEach((btn, idx) => {
      btn.setAttribute('tabindex', '-1');
      btn.addEventListener('click', () => showShot(idx));
    });
    showcaseMarquee.appendChild(clone);
    showcaseMarquee.classList.add('is-running');

    if (showcasePauseBtn) {
      showcasePauseBtn.addEventListener('click', () => {
        userPausedMarquee = !userPausedMarquee;
        showcaseMarquee.classList.toggle('is-paused', userPausedMarquee);
        showcasePauseBtn.setAttribute('aria-pressed', String(userPausedMarquee));
        showcasePauseBtn.textContent = userPausedMarquee ? 'Resume motion' : 'Pause motion';
      });
    }
  }

  if (closeShotModalBtn && shotModal) {
    closeShotModalBtn.addEventListener('click', closeShotDialog);
    shotModal.addEventListener('click', (e) => {
      if (e.target === shotModal) closeShotDialog();
    });
    shotModal.addEventListener('close', () => {
      if (showcaseMarquee && !userPausedMarquee) showcaseMarquee.classList.remove('is-paused');
    });
  }
  if (shotModalPrev) shotModalPrev.addEventListener('click', () => showShot(activeShotIndex - 1));
  if (shotModalNext) shotModalNext.addEventListener('click', () => showShot(activeShotIndex + 1));

  // Tarsi-style staggered Blur + Rise scroll reveals
  if (!reducedMotion && 'IntersectionObserver' in window) {
    document.documentElement.classList.add('has-reveal');
    const revealGroups = [
      '.hero-grid > *',
      '.feature-grid .feature-card',
      '.showcase-viewport',
      '.feedback-layout > *',
      '.support-grid > *'
    ];
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return;
          const el = entry.target;
          el.classList.add('is-visible');
          observer.unobserve(el);
          setTimeout(() => {
            el.classList.remove('tarsi-reveal', 'is-visible');
            el.style.transitionDelay = '';
          }, 750);
        });
      },
      { threshold: 0.1, rootMargin: '0px 0px -6% 0px' }
    );

    revealGroups.forEach((selector) => {
      document.querySelectorAll(selector).forEach((el, idx) => {
        el.classList.add('tarsi-reveal');
        el.style.transitionDelay = `${Math.min(idx * 45, 160)}ms`;
        observer.observe(el);
      });
    });
  }
})();
