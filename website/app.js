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

  function showBanner(kind, text) {
    if (!banner) return;
    banner.className = `status-banner show ${kind}`;
    banner.textContent = text;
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
    const fd = new FormData();
    fd.append('_subject', `[TAMO FEEDBACK] ${cat}`);
    fd.append('_template', 'table');
    fd.append('_captcha', 'false');
    fd.append('Category', cat);
    fd.append('App Area', areaEl?.value || 'TAMO');
    fd.append('Version', versionEl?.value || '0.12.0 (14)');
    if (deviceEl?.value.trim()) fd.append('Device', deviceEl.value.trim());
    if (reply) {
      fd.append('email', reply);
      fd.append('Reply Email', reply);
    }
    fd.append('Message', msg);
    if (file) fd.append('attachment', file);

    if (submitBtn) {
      submitBtn.disabled = true;
      submitBtn.textContent = 'Sending...';
    }

    try {
      const res = await fetch(FORM_ACTION, {
        method: 'POST',
        headers: { Accept: 'application/json' },
        body: fd,
      });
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
          showBanner('err', `One-time FormSubmit activation required: confirm the activation email sent to ${RECIPIENT}, or click "Open email app" below.`);
        } else {
          showBanner('err', `Could not submit online (${msgText}). Please use "Open email app" to email ${RECIPIENT}.`);
        }
      }
    } catch {
      showBanner('err', `Network submission unavailable. Use "Open email app" or "Copy feedback" to contact ${RECIPIENT}.`);
    } finally {
      if (submitBtn) {
        submitBtn.disabled = false;
        submitBtn.textContent = 'Send feedback';
      }
    }
  });
})();
