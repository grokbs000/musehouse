(function(stage, url, prompt, baseline) {
  if(location.origin !== 'https://muse.ai' || ((stage === 'draft' || stage === 'send') && location.href !== url))
    return {state:'網址變更，請重新指定頁面'};
  const visible = e => e.getClientRects().length && getComputedStyle(e).visibility === 'visible'
    && !e.closest('[inert],[aria-hidden=true]');
  const find = selector => Array.from(document.querySelectorAll(selector)).filter(visible);
  const text = e => (e.innerText || e.textContent || '').trim();
  const name = e => (e.getAttribute('aria-label') || e.title || text(e)).trim();
  // Rich editors change line breaks and spaces, so only the words are compared.
  const words = s => (s || '').replace(/[\s\u00a0\u200b\ufeff]+/g,' ').trim();
  const buttons = find('button,[role=button]');
  const assistant = '[data-message-author-role="assistant"],[data-role="assistant"],[data-testid="assistant-message"],[data-author="assistant"],[data-message-role="assistant"]';
  const messages = find(assistant).filter(e=>!e.parentElement.closest(assistant)).map(text).filter(Boolean);
  const last = messages[messages.length-1] || '';
  // Muse answers one request with many messages, so a reply is everything after that request.
  const person = '[data-message-role="user"],[data-message-author-role="user"],[data-role="user"],[data-author="user"]';
  const turns = find(assistant+','+person).filter(e=>!e.parentElement.closest(assistant+','+person));
  const after = i => {
    const out = [];
    for(let n=i+1;n<turns.length && !turns[n].matches(person);n++) { const t=text(turns[n]); if(t) out.push(t); }
    return out.join('\n\n');
  };
  const asked = turns.reduce((list,e,i)=>{
    const key = words(prompt).slice(0,80);
    if(key && e.matches(person) && words(text(e)).includes(key)) list.push(i);
    return list;
  },[]);
  const answer = asked.length ? after(asked[asked.length-1]) : '';
  const busy = buttons.some(b=>/^(stop( generating| response| task)?|停止(生成|回應|回覆|任務)?)$/i.test(name(b)))
    || find('[aria-busy=true],[data-streaming=true]').length > 0;
  // Muse pauses for permission. The choice is always left to the account owner; nothing here clicks it.
  const has = p => buttons.some(b=>p.test(name(b)));
  const approval = has(/^(allow once|allow for this (task|site)|always allow|允許一次|僅允許(這|此)一?次|(在此任務中允許|允許(這項|此)任務)|一律允許|仅允许一次|允许一次)$/i)
    || (has(/^(allow|approve|允許|批准|核准|允许)$/i) && has(/^(deny|don.t allow|拒絕|不允許|拒绝|不允许)$/i));
  const limit = find('[role=alert],[role=alertdialog],[role=dialog],[role=status]').map(text)
    .some(t=>/usage limit|用量(已達)?上限|使用(量)?(上限|限制)|用量限制/i.test(t));
  const fields = find('textarea,[contenteditable=true],[contenteditable=plaintext-only]')
    .filter(e=>!e.disabled && !e.readOnly && !e.closest('form:has(input[type=password])'));
  const sender = field => {
    const named = buttons.filter(b=>/^(send( message| prompt)?|傳送(訊息)?|送出(訊息)?|發送(訊息)?|发送(消息)?)$/i.test(name(b)));
    if(named.length || !field || !field.closest('form')) return named;
    return buttons.filter(b=>b.type==='submit' && b.closest('form')===field.closest('form'));
  };
  if(stage==='inspect') {
    // Structure only. No conversation text, names or addresses leave the page.
    const ids = {};
    find('[data-testid],[data-role],[data-author],[data-message-author-role],[data-message-role]').forEach(e=>{
      for(const a of ['data-testid','data-role','data-author','data-message-author-role','data-message-role']) {
        const v = e.getAttribute(a);
        if(v && /^[a-z][a-z_-]{0,39}$/i.test(v)) ids[a+'='+v] = (ids[a+'='+v]||0)+1;
      }
    });
    return {state:'inspect',login:!!find('input[type=password],input[autocomplete=username],input[type=email],input[type=tel]').length,
      fields:fields.length,field:fields[0]?fields[0].tagName.toLowerCase():'',send:sender(fields[0]).length,
      messages:messages.length,asks:turns.filter(e=>e.matches(person)).length,busy,approval,limit,
      marks:Object.keys(ids).slice(0,40).map(k=>k+' ×'+ids[k])};
  }
  if(stage==='status') {
    // Read only. Used to show what each Muse is doing.
    const signIn = find('a,button,[role=button]').some(b=>/^(log ?in|sign ?in|登入|登錄|登录)$/i.test(name(b)))
      || find('input[type=password],input[autocomplete=username],input[type=email],input[type=tel]').length > 0;
    const now = approval ? 'approval' : limit ? 'limit' : fields.length && busy ? 'working'
      : fields.length ? 'idle' : signIn ? 'login' : busy ? 'loading' : 'unknown';
    return {state:'status',now,text:['approval','working','idle'].includes(now) ? last.slice(0,300) : ''};
  }
  if(stage==='read') {
    if(approval) return {state:'approval',text:answer || (last===baseline.last?'':last)};
    if(limit) return {state:'limit'};
    if(asked.length) {
      // The same request may have been sent before; its old answer is not the new one.
      const fresh = baseline.asked===undefined || asked.length>baseline.asked || answer!==baseline.answer;
      return busy || !answer || !fresh ? {state:'wait',busy} : {state:'reply',text:answer};
    }
    if(busy || !last || words(last)===words(prompt) || messages.length <= baseline.count || last===baseline.last)
      return {state:'wait',busy};
    return {state:'reply',text:last};
  }
  if(approval) return {state:'有待批准的項目，未送出'};
  if(limit) return {state:'limit'};
  if(busy) return {state:'wait',busy};
  if(!fields.length) return {state:'wait'};
  if(fields.length!==1) return {state:'輸入框不唯一，未送出'};
  const field = fields[0];
  const plain = field.tagName==='TEXTAREA';
  const value = plain ? field.value : field.innerText;
  if(stage==='draft') {
    if(words(value)) return {state:'已有草稿，未覆寫'};
    field.focus();
    if(plain) {
      Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(field,prompt);
      field.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:prompt}));
    } else {
      // Goes through the editor's own input handling, so its internal state matches what is shown.
      const range = document.createRange(); range.selectNodeContents(field);
      const selection = getSelection(); selection.removeAllRanges(); selection.addRange(range);
      if(!document.execCommand('insertText',false,prompt) && !words(field.innerText)) {
        field.textContent=prompt;
        field.dispatchEvent(new InputEvent('input',{bubbles:true,inputType:'insertText',data:prompt}));
      }
    }
    return {state:'drafted'};
  }
  if(stage!=='send'||words(value)!==words(prompt)) return {state:'草稿不符，未送出'};
  const send = sender(field);
  if(send.length>1) return {state:'傳送按鈕不唯一'};
  if(!send.length||send[0].disabled||send[0].getAttribute('aria-disabled')==='true') return {state:'wait'};
  if(field.closest('form') && field.closest('form')!==send[0].closest('form')) return {state:'傳送按鈕不符'};
  send[0].click();
  return {state:'clicked',count:messages.length,last,asked:asked.length,answer};
})
