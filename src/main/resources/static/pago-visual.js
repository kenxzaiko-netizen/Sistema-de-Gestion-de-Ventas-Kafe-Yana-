(() => {
    const select = document.querySelector('#metodo'),
        form = document.querySelector('#form-compra');
    document.querySelectorAll('input[name="pago_visual"]').forEach(r => r.addEventListener('change', () => {
        if (r.checked) select.value = r.value
    }));
    form.addEventListener('reset', () => {
        select.value = 'EFECTIVO';
    });
})();
