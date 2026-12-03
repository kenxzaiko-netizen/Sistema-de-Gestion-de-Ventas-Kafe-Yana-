(async () => {
    try {
        const respuesta = await fetch('/api/sesion', {
            cache: 'no-store'
        });
        if (!respuesta.ok) return;
        const sesion = await respuesta.json();
        const enlaces = document.querySelector('[data-navegacion]');
        if (enlaces) {
            enlaces.replaceChildren();
            const agregar = (nombre, url) => {
                const a = document.createElement('a');
                a.textContent = nombre;
                a.href = url;
                enlaces.append(a);
            };
            agregar('Ver productos', '/index.html#menu');
            if (sesion.rol === 'CLIENTE') agregar('Mis pedidos', '/compras.html');
            if (['EMPLEADO', 'GERENTE'].includes(sesion.rol)) agregar('Pedidos del equipo', '/empleado.html');
            if (sesion.rol === 'GERENTE') agregar('Gerencia', '/gerente.html');
            if (!sesion.autenticado) agregar('Iniciar sesión', '/ingreso.html');
            else {
                const nombre = document.createElement('span');
                nombre.className = 'sesion-nombre';
                nombre.textContent = sesion.nombre;
                enlaces.append(nombre);
            }
        }
        const token = await (await fetch('/api/csrf')).json();
        document.querySelectorAll('form[action="/logout"] input[name="_csrf"]').forEach(n => n.value = token.token);
    } catch (error) {
        console.warn('No se pudo actualizar la navegación');
    }
})();
