// Runs chat.js in real Chromium against sample pages served as https://muse.ai. No network is used.
const assert=require('node:assert/strict'),fs=require('fs');
let playwright;
try{playwright=require('playwright')}catch{
  try{playwright=require(require('child_process').execSync('npm root -g').toString().trim()+'/playwright')}
  catch{console.log('略過：請先執行 npm i -g playwright && npx playwright install chromium');process.exit(0)}
}
const source=fs.readFileSync(__dirname+'/../app/src/main/assets/chat.js','utf8');
const url='https://muse.ai/';
const page=(editor,send)=>`<!doctype html><meta charset=utf8><div id=log><div data-role="assistant">old</div></div>
<form onsubmit="event.preventDefault();sent.push(window.model);clearBox()">${editor}${send}</form><div id=extra></div>
<script>window.sent=[];window.model='';const box=document.querySelector('.box');
box.addEventListener('input',()=>{window.model=box.value??box.innerText});
window.clearBox=()=>{if('value' in box)box.value='';else box.textContent=''};</script>`;
const kinds={
  textarea:page('<textarea class=box></textarea>','<button aria-label="Send">x</button>'),
  editable:page('<div class=box contenteditable=true style="min-height:20px;white-space:pre-wrap"></div>','<button aria-label="傳送">x</button>'),
  submit:page('<textarea class=box></textarea>','<button type=submit><svg width=9 height=9></svg></button>')
};
(async()=>{
  const browser=await playwright.chromium.launch(process.env.CHROME?{executablePath:process.env.CHROME}:{});
  for(const [kind,html] of Object.entries(kinds)){
    const tab=await browser.newPage();
    await tab.route('**/*',r=>r.fulfill({contentType:'text/html',body:html}));
    const run=(...a)=>tab.evaluate(`${source}(${a.map(x=>JSON.stringify(x)).join(',')})`);
    const extra=h=>tab.evaluate(h=>{document.getElementById('extra').innerHTML=h},h);
    const reply=t=>tab.evaluate(t=>{const d=document.createElement('div');d.dataset.role='assistant';d.textContent=t;document.getElementById('log').append(d)},t);
    await tab.goto(url);
    const prompt='第一行 <b>&"\'\n第二行\n\n- 項目';
    assert.equal((await run('draft',url+'x',prompt)).state,'網址變更，請重新指定頁面');
    await extra('<button>Allow once</button><button>Deny</button>');
    assert.match((await run('draft',url,prompt)).state,/待批准/);
    await extra('<div role=alert>You reached your free usage limit</div>');
    assert.equal((await run('draft',url,prompt)).state,'limit');
    await extra('');
    assert.equal((await run('draft',url,prompt)).state,'drafted',kind);
    assert.equal((await run('draft',url,prompt)).state,'已有草稿，未覆寫');
    assert.equal((await run('send',url,'其他內容')).state,'草稿不符，未送出');
    const base=await run('send',url,prompt);
    assert.equal(base.state,'clicked',kind+JSON.stringify(base));
    const sent=await tab.evaluate(()=>sent);
    assert.equal(sent.length,1);assert.equal(sent[0].replace(/\s+/g,' ').trim(),prompt.replace(/\s+/g,' '),kind);
    assert.equal((await run('read',url,prompt,base)).state,'wait');
    await extra('<button>Stop generating</button>');await reply('部分');
    assert.deepEqual(await run('read',url,prompt,base),{state:'wait',busy:true});
    // An approval card is reported and never pressed.
    await extra('<button onclick="window.pressed=1">Allow for this task</button><button onclick="window.pressed=1">Deny</button>');
    assert.deepEqual(await run('read',url,prompt,base),{state:'approval',text:'部分'});
    assert.equal(await tab.evaluate(()=>window.pressed),undefined);
    await extra('');await reply('完成的回覆');
    assert.deepEqual(await run('read',url,prompt,base),{state:'reply',text:'完成的回覆'});
    // Collecting later ignores the count but not the text that was there before sending.
    assert.equal((await run('read',url,prompt,{count:-1,last:'完成的回覆'})).state,'wait');
    // Ordinary words about limits or permission in a reply are not system notices.
    await reply('Please allow me to explain the usage limit');
    assert.equal((await run('read',url,prompt,base)).state,'reply');
    await tab.evaluate(()=>{const d=document.createElement('div');d.dataset.testid='user-王小明-123';d.textContent='x';document.body.append(d)});
    const info=await run('inspect','','',null);
    assert.equal(info.fields,1);assert.equal(info.send,1);assert.equal(info.login,false);
    assert.ok(!JSON.stringify(info).includes('王小明'));assert.ok(!JSON.stringify(info).includes('完成的回覆'));
    await tab.close();
  }
  await browser.close();
  console.log('chat.js：textarea、contenteditable、submit 三種頁面通過');
})().catch(e=>{console.error(e);process.exit(1)});
