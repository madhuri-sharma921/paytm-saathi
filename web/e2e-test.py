import os
os.makedirs(os.path.join(os.path.dirname(os.path.abspath(__file__)),"shots"), exist_ok=True)
from playwright.sync_api import sync_playwright
import re, sys
errors=[]
with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_page(viewport={'width':1250,'height':880})
    pg.on('console', lambda m: errors.append(m.text) if m.type=='error' else None)
    pg.on('pageerror', lambda e: errors.append(str(e)))
    pg.goto('file://'+__import__('os').path.abspath(__import__('os').path.join(__import__('os').path.dirname(__file__),'dist','Saathi-demo.html'))+'')
    pg.wait_for_selector('.m.bot')
    def txt(): return pg.inner_text('#body')
    assert '₹4,180' in txt() and '₹920 less' in txt()
    pg.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/01-home.png')
    # advance via quick reply
    pg.click('button[data-act=ADVANCE]'); pg.wait_for_selector('.card.OK')
    t=txt(); assert '₹3,000' in t and '39.1%' in t and '₹45' in t, t
    pg.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/02-offer.png')
    pg.click('button[data-act=ACCEPT]')
    pg.wait_for_function("document.body.innerText.includes('on its way')")
    # typed hindi scam message
    pg.fill('#txt','कोई कह रहा है KYC खत्म हो जाएगा। क्या ये सच है?'); pg.click('#send')
    pg.wait_for_selector('.card.WARN')
    assert 'स्कैम शील्ड' in txt()
    pg.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/03-scam-hi.png')
    pg.click('button[data-act=REPORT]')
    assert '#SH-20418' in txt(), txt()[-400:]
    # back to English, grievance
    pg.click('#en'); pg.wait_for_selector('.m.bot')
    pg.click('button[data-act=GRIEVANCE]'); pg.wait_for_selector('.card.OK')
    assert '#SH-20419' in txt()
    # money tab
    pg.click('[data-tab="1"]'); pg.wait_for_selector('text=Cash advance')
    t=txt(); assert 'Still to repay' in t and '₹3,045' in t, t
    pg.click('#cover + u') if False else None
    pg.evaluate("document.getElementById('cover').click()")
    pg.evaluate("document.getElementById('save').click()")
    for i in range(3): pg.click('#nextday')
    pg.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/04-money.png', full_page=False)
    pg.evaluate("document.getElementById('slow').click()")
    pg.click('#nextday')
    t=txt(); assert 'Thin week' in t, t
    pg.evaluate("document.querySelector('#body .scroll').scrollTop=520")
    pg.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/05-money-slow.png')
    # shield
    pg.click('[data-tab="2"]'); pg.click('[data-sample="1"]'); pg.click('#scan')
    pg.wait_for_selector('text=Likely scam'); pg.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/06-shield.png')
    # help
    pg.click('[data-tab="3"]'); pg.click('[data-hours="8"]'); pg.click('[data-hours="24"]')
    t=txt(); assert 'Resolved' in t, t
    pg.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/07-help.png')
    # fresh page: KFS flow on money tab (new context)
    pg2 = b.new_page(viewport={'width':1250,'height':880}); pg2.goto('file://'+__import__('os').path.abspath(__import__('os').path.join(__import__('os').path.dirname(__file__),'dist','Saathi-demo.html'))+'')
    pg2.click('[data-tab="1"]'); pg2.wait_for_selector('#review'); pg2.click('#review'); pg2.wait_for_selector('.modal')
    pg2.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/08-kfs.png')
    assert pg2.is_disabled('#accept')
    pg2.evaluate("document.getElementById('agree').click()"); pg2.click('#accept')
    pg2.wait_for_selector('text=Still to repay')
    # voice fallback path (headless chromium has no speech recognition -> scripted demo)
    pg3 = b.new_page(viewport={'width':1250,'height':880}); pg3.add_init_script('window.webkitSpeechRecognition=undefined;window.SpeechRecognition=undefined;'); pg3.goto('file://'+__import__('os').path.abspath(__import__('os').path.join(__import__('os').path.dirname(__file__),'dist','Saathi-demo.html'))+'')
    pg3.click('#mic'); pg3.wait_for_function("document.body.innerText.includes('Advance offer')", timeout=8000)
    # mocked recogniser that errors (mic blocked) -> scripted phrase still runs
    pg4 = b.new_page(viewport={'width':1250,'height':880})
    pg4.add_init_script("window.SpeechRecognition=window.webkitSpeechRecognition=function(){this.start=()=>{setTimeout(()=>{this.onstart&&this.onstart();setTimeout(()=>this.onerror({error:'not-allowed'}),100)},50)};this.stop=()=>{}};")
    pg4.goto('file://'+__import__('os').path.abspath(__import__('os').path.join(__import__('os').path.dirname(__file__),'dist','Saathi-demo.html'))+''); pg4.click('#mic'); pg4.wait_for_function("document.body.innerText.includes('Advance offer')", timeout=8000)
    # mocked recogniser that returns Hindi speech
    pg5 = b.new_page(viewport={'width':1250,'height':880})
    pg5.add_init_script("window.SpeechRecognition=window.webkitSpeechRecognition=function(){this.start=()=>{setTimeout(()=>{this.onstart&&this.onstart();this.onresult({results:[Object.assign([{transcript:'मुझे पैसे चाहिए'}],{isFinal:true})]})},50)};this.stop=()=>{}};")
    pg5.goto('file://'+__import__('os').path.abspath(__import__('os').path.join(__import__('os').path.dirname(__file__),'dist','Saathi-demo.html'))+''); pg5.click('#mic'); pg5.wait_for_function("document.body.innerText.includes('एडवांस ऑफर')", timeout=8000)
    pg5.screenshot(path=''+__import__('os').path.join(__import__('os').path.dirname(__file__),'shots')+'/09-voice-hi.png')
    b.close()
print('E2E OK; page errors:', [e for e in errors if 'speech' not in e.lower()])
