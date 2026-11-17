if (new URLSearchParams(location.search).get('embedded') === '1') {
  document.body.classList.add('embedded');
  const close = () => window.parent.postMessage({ type: 'entoru-close' }, '*');
  const button = document.querySelector('#close-popup');
  button.hidden = false;
  button.addEventListener('click', close);
  document.addEventListener('keydown', event => { if (event.key === 'Escape') close(); });
}
