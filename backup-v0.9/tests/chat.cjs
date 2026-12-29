const assert=require('node:assert/strict');
const run=eval(require('fs').readFileSync('app/src/main/assets/chat.js','utf8'));
const url='https://muse.ai/';
global.location={origin:'https://muse.ai',href:url};
global.getComputedStyle=()=>({visibility:'visible'});
global.InputEvent=class {};
const element = innerText=>({innerText,getClientRects:()=>[1],closest:()=>null,getAttribute:()=>null});
global.HTMLTextAreaElement=class {
  get value(){return this.v||''}
  set value(x){this.v=x}
  focus(){} dispatchEvent(){}
};
let fields,buttons,messages;
global.document={querySelectorAll:s=>s.startsWith('button')?buttons:s.startsWith('textarea')?fields:s.startsWith('[data-message')?messages:[]};
for(let i=1;i<=30;i++){
  let clicks=0;
  fields=[Object.assign(new HTMLTextAreaElement(),element(''),{tagName:'TEXTAREA'})];
  buttons=[{...element('Send'),click:()=>clicks++}];
  messages=[element('old')];
  const prompt=i<16?'shared':"個別\n"+i;
  assert.equal(run('draft',url,prompt).state,'drafted');
  assert.equal(run('draft',url,prompt).state,'已有草稿，未覆寫');
  buttons.push(buttons[0]);
  assert.equal(run('send',url,prompt).state,'傳送按鈕不唯一');
  buttons.pop();
  const base=run('send',url,prompt);
  assert.equal(clicks,1);
  assert.equal(run('read',url,prompt,base).state,'wait');
  messages.push(element('reply'+i));
  buttons.push(element('Stop generating'));
  assert.equal(run('read',url,prompt,base).state,'wait');
  buttons.pop();
  assert.equal(run('read',url,prompt,base).text,'reply'+i);
}
location.origin='https://example.com';
assert.match(run('draft',url,'oops').state,/網址變更/);
console.log('30 simulated prompt and reply cycles passed');
