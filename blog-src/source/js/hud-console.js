/* 深空工程控制台 - 轻量状态刷新（仅时钟与年份，无复杂动画） */
(function () {
  'use strict';

  var timeEl = document.getElementById('hud-clock-time');
  var dateEl = document.getElementById('hud-clock-date');
  var yearEl = document.getElementById('hud-footer-year');

  if (yearEl) {
    yearEl.textContent = String(new Date().getFullYear());
  }

  if (!timeEl && !dateEl) return;

  var timeFmt = null;
  var dateFmt = null;
  try {
    timeFmt = new Intl.DateTimeFormat('zh-CN', {
      timeZone: 'Asia/Shanghai',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false
    });
    dateFmt = new Intl.DateTimeFormat('zh-CN', {
      timeZone: 'Asia/Shanghai',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      weekday: 'short'
    });
  } catch (e) {
    // 浏览器不支持时回退为本地时间
  }

  function pad(n) {
    return n < 10 ? '0' + n : String(n);
  }

  function tick() {
    var now = new Date();
    if (timeEl) {
      timeEl.textContent = timeFmt
        ? timeFmt.format(now)
        : pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds());
    }
    if (dateEl) {
      dateEl.textContent = dateFmt
        ? dateFmt.format(now) + ' / CST'
        : now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate());
    }
  }

  tick();
  window.setInterval(tick, 1000);
})();
