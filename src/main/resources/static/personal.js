(() => {
    const empleado = document.querySelector('#empleado-atendio');
    const estado = document.querySelector('#personal-estado');
    const caja = document.createElement('aside');
    caja.className = 'personal-flotante';
    caja.setAttribute('aria-live', 'polite');
    const titulo = document.createElement('strong');
    titulo.textContent = '● Personal en horario';
    const contenido = document.createElement('span');
    contenido.textContent = 'Consultando…';
    caja.append(titulo, contenido);
    document.body.append(caja);

    async function actualizar() {
        try {
            const r = await fetch('/api/personal/activos', {
                cache: 'no-store'
            });
            if (!r.ok) throw new Error('No se pudo consultar');
            const lista = await r.json();
            contenido.textContent = lista.length ? lista.map(e => e.nombre).join(' · ') : 'No hay personal en horario asignado.';
            if (empleado) {
                const elegido = empleado.value;
                empleado.replaceChildren(new Option('Sin seleccionar', ''));
                lista.forEach(e => empleado.add(new Option(e.nombre, String(e.id))));
                if (lista.some(e => String(e.id) === elegido)) empleado.value = elegido;
                if (estado) estado.textContent = lista.length ? 'Selecciona a quien te atendió, si deseas calificar.' : 'Sin empleados en horario. Puedes comprar sin calificar.';
            }
        } catch (e) {
            contenido.textContent = 'No disponible en este momento.';
            if (estado) estado.textContent = 'No se pudo cargar el personal. Puedes comprar sin calificar.';
        }
    }
    actualizar();
    setInterval(actualizar, 60000);
})();
