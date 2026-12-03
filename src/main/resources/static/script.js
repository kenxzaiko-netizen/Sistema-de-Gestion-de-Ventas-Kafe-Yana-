(() => {
    const root = document.querySelector('#novedadesCarousel'),
        slides = [...root.querySelectorAll('.carousel-item')],
        count = document.querySelector('#count'),
        pause = document.querySelector('#pause');
    let active = 0,
        running = !matchMedia('(prefers-reduced-motion: reduce)').matches,
        timer = null;
    const boot = window.bootstrap?.Carousel ? new bootstrap.Carousel(root, {
        interval: false,
        touch: true,
        ride: false
    }) : null;

    function show(i) {
        active = (i + slides.length) % slides.length;
        if (boot) boot.to(active);
        else slides.forEach((s, n) => s.classList.toggle('active', n === active));
        count.textContent = String(active + 1).padStart(2, '0') + ' / 03'
    }

    function run() {
        clearInterval(timer);
        if (running) timer = setInterval(() => show(active + 1), 6000);
        pause.textContent = running ? 'Pausar' : 'Reproducir';
        pause.setAttribute('aria-label', running ? 'Pausar anuncios' : 'Reproducir anuncios')
    }
    document.querySelector('#next').addEventListener('click', () => {
        show(active + 1);
        run()
    });
    document.querySelector('#previous').addEventListener('click', () => {
        show(active - 1);
        run()
    });
    pause.addEventListener('click', () => {
        running = !running;
        run()
    });
    root.addEventListener('slid.bs.carousel', e => {
        active = e.to;
        count.textContent = String(active + 1).padStart(2, '0') + ' / 03'
    });
    let start = 0;
    root.addEventListener('touchstart', e => start = e.touches[0].clientX, {
        passive: true
    });
    root.addEventListener('touchend', e => {
        if (!boot) {
            let diff = e.changedTouches[0].clientX - start;
            if (Math.abs(diff) > 45) {
                show(active + (diff < 0 ? 1 : -1));
                run()
            }
        }
    }, {
        passive: true
    });
    const toggle = document.querySelector('.menu-toggle'),
        links = document.querySelector('.navlinks');
    toggle.addEventListener('click', () => {
        let open = links.classList.toggle('open');
        toggle.setAttribute('aria-expanded', String(open))
    });
    links.addEventListener('click', e => {
        if (e.target.closest('a')) {
            links.classList.remove('open');
            toggle.setAttribute('aria-expanded', 'false')
        }
    });
    run()
})();
