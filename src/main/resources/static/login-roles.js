(async () => {
    const aviso = document.querySelector('#login-aviso');
    try {
        const respuesta = await fetch('/api/csrf');
        if (!respuesta.ok) throw new Error('csrf');
        const token = await respuesta.json();
        const campo = document.querySelector('#csrf');
        if (campo) campo.value = token.token;
        if (aviso && location.search.includes('error')) aviso.textContent = 'Correo o contraseña incorrectos.';
        const formulario = document.querySelector('#registro');
        if (formulario) formulario.addEventListener('submit', async evento => {
            evento.preventDefault();
            const mensaje = document.querySelector('#mensaje');
            try {
                const r = await fetch('/api/registro', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        [token.headerName]: token.token
                    },
                    body: JSON.stringify({
                        nombre: document.querySelector('#nombre').value,
                        correo: document.querySelector('#correo').value,
                        clave: document.querySelector('#clave').value
                    })
                });
                if (!r.ok) {
                    mensaje.textContent = r.status === 409 ? 'Ese correo ya está registrado.' : 'No se pudo crear la cuenta. Comprueba los datos.';
                    return;
                }
                formulario.reset();
                mensaje.textContent = 'Cuenta creada. Ya puedes iniciar sesión.';
            } catch (error) {
                mensaje.textContent = 'No se pudo conectar con el servidor.';
            }
        });
    } catch (error) {
        const destino = aviso || document.querySelector('#mensaje');
        if (destino) destino.textContent = 'No se pudo conectar con el servidor. Recarga la página.';
    }
})();
