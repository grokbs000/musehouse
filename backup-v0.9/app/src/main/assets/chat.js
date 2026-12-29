(function(stage, url, prompt, baseline) {
  if(location.origin !== 'https://muse.ai' || (stage !== 'read' && location.href !== url))
    return {state:'網址變更，請重新指定頁面'};
  const visible = e => e.getClientRects().length && getComputedStyle(e).visibility === 'visible'
    && !e.closest('[inert],[aria-hidden=true]');
  const find = selector => Array.from(document.querySelectorAll(selector)).filter(visible);
  const text = e => (e.innerText || e.textContent || '').trim();
  const name = e => (e.getAttribute('aria-label') || e.title || text(e)).trim();
  const buttons = find('button,[role=button]');
  const messages = find('[data-message-author-role="assistant"],[data-role="assistant"],[data-testid="assistant-message"],[data-author="assistant"],[data-message-role="assistant"]')
    .map(text).filter(Boolean);
  const last = messages[messages.length-1] || '';
  const busy = buttons.some(b=>/^(stop( generating| response)?|停止(生成|回應|回覆)?)$/i.test(name(b)))
    || find('[aria-busy=true],[data-streaming=true]').length;
  if(stage==='read') {
    if(busy || !last || last===prompt || messages.length <= baseline.count || last===baseline.last)
      return {state:'wait'};
    return {state:'reply',text:last};
  }
  if(busy) return {state:'wait'};
  const fields = find('textarea,[contenteditable=true],[contenteditable=plaintext-only]')
    .filter(e=>!e.disabled && !e.readOnly && !e.closest('form:has(input[type=password])'));
  if(!fields.length) return {state:'wait'};
  if(fields.length!==1) return {state:'輸入框不唯一，未送出'};
  const field = fields[0];
  const plain = field.tagName==='TEXTAREA';
  const value = (plain ? field.value : field.innerText).trim();
  if(stage==='draft') {
    if(value) return {state:'已有草稿，未覆寫'};
    field.focus();
    if(plain) Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(field,prompt);
    else field.textContent=prompt;
    field.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:prompt}));
    return {state:'drafted'};
  }
  if(stage!=='send'||value!==prompt) return {state:'草稿不符，未送出'};
  const send = buttons.filter(b=>/^(send( message| prompt)?|傳送(訊息)?|送出(訊息)?|發送(訊息)?|发送(消息)?)$/i.test(name(b)));
  if(send.length>1) return {state:'傳送按鈕不唯一'};
  if(!send.length||send[0].disabled||send[0].getAttribute('aria-disabled')==='true') return {state:'wait'};
  if(field.closest('form') && field.closest('form')!==send[0].closest('form')) return {state:'傳送按鈕不符'};
  send[0].click();
  return {state:'clicked',count:messages.length,last};
})
