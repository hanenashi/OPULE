(function () {
  'use strict';
  const O = globalThis.Opule;

  O.createQueueOrder = function (list, moved) {
    const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
    const animations = new WeakMap();
    let drag;
    function move(row, rows, index) {
      const from = rows.indexOf(row);
      if (from < 0 || from === index || index < 0 || index >= rows.length) return;
      const positions = rows.map(item => [item, item.offsetTop]);
      const target = rows[index];
      list.insertBefore(row, index > from ? target.nextSibling : target);
      for (const [item, top] of positions) {
        animations.get(item)?.cancel();
        const offset = top - item.offsetTop;
        if (offset && item !== drag?.row && !reducedMotion.matches) {
          animations.set(item, item.animate([{ transform: `translateY(${offset}px)` }, { transform: 'none' }], 160));
        }
      }
      moved(from, index);
    }

    list.addEventListener('pointermove', event => {
      if (drag?.id !== event.pointerId) return;
      const rows = Array.from(list.children);
      const from = rows.indexOf(drag.row);
      if (from < 0) return;
      let target = from;
      const center = row => {
        const bounds = row.getBoundingClientRect();
        return bounds.top + bounds.height / 2;
      };
      while (target > 0 && event.clientY < center(rows[target - 1])) target--;
      while (target < rows.length - 1 && event.clientY > center(rows[target + 1])) target++;
      move(drag.row, rows, target);
    });

    list.addEventListener('lostpointercapture', event => {
      if (drag?.id !== event.pointerId) return;
      drag.row.classList.remove('dragging');
      drag = null;
    });

    return (handle, row) => {
      handle.setAttribute('aria-keyshortcuts', 'ArrowUp ArrowDown');
      handle.addEventListener('pointerdown', event => {
        if (!event.isPrimary || event.button !== 0) return;
        event.preventDefault();
        list.setPointerCapture(event.pointerId);
        drag = { row, id: event.pointerId };
        row.classList.add('dragging');
      });
      handle.addEventListener('keydown', event => {
        if (!['ArrowUp', 'ArrowDown'].includes(event.key)) return;
        event.preventDefault();
        const rows = Array.from(list.children);
        move(row, rows, rows.indexOf(row) + (event.key === 'ArrowUp' ? -1 : 1));
        handle.focus({ preventScroll: true });
      });
    };
  };
})();
