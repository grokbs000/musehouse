(() => {
  if (location.origin !== 'https://muse.ai') return null;
  const visible = node => node.getClientRects().length &&
    getComputedStyle(node).visibility === 'visible' &&
    !node.closest('[hidden],[aria-hidden=true],[inert],[data-message-id],[data-message-author-role],article,[role=log]');
  const nodes = query => [...document.querySelectorAll(query)].filter(visible);
  const read = (query, attr) => {
    const values = nodes(query).filter(n=>!n.closest("[contenteditable=true]")).map(n => (n.getAttribute(attr) || n.innerText || n.getAttribute('aria-label') || '')
      .replace(/\s+/g,' ').trim()).filter(v => v && v.length<=64 && !v.includes('@') && !/^https?:/i.test(v));
    return new Set(values).size===1 ? values[0] : '';
  };
  if(nodes('input[type=password],input[autocomplete=username],input[autocomplete=one-time-code],input[type=email]').length)
    return null;
  const name = read('[data-muse-name],[data-testid="muse-name"],[data-testid="agent-name"],[data-testid="assistant-name"],[data-testid="muse-profile"] [itemprop=name]', 'data-muse-name');
  return {name};
})()
