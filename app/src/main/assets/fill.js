(function(profiles){
'use strict';
if(location.protocol!=='https:' || (location.port && location.port!=='443') || !['ttdevasthanams.ap.gov.in','tirupatibalaji.ap.gov.in'].includes(location.hostname) || window.top!==window.self) return {error:'Unsupported page'};
const norm=s=>String(s||'').toLowerCase().replace(/[\s_*:.\-]+/g,'').replace(/\d+$/,'');
const aliases={name:['pilgrimname','nameofthepilgrim','devoteename','passengername','fullname'],age:['age','pilgrimage','passengerage'],gender:['gender','sex','pilgrimgender'],idType:['photoidtype','idtype','prooftype','identityprooftype','photoidproof'],idNumber:['photoidnumber','idnumber','idno','proofnumber','identityproofnumber','photoidno']};
const fields=Array.from(document.querySelectorAll('input,select')).filter(e=>!e.disabled&&!e.readOnly&&e.getClientRects().length>0&&getComputedStyle(e).visibility==='visible'&&(e.tagName==='SELECT'||['text','number','tel'].includes(e.type)));
const keys=e=>[e.name,e.id,e.placeholder,e.getAttribute('aria-label'),...Array.from(e.labels||[]).map(l=>l.textContent)].map(norm);
const sets=Object.fromEntries(Object.keys(aliases).map(k=>[k,fields.filter(e=>keys(e).some(s=>aliases[k].includes(s)))]));
const all=Object.values(sets).flat();
if(new Set(all).size!==all.length)return {error:'Ambiguous field labels. Enter manually.'};
if(sets.name.length!==profiles.length||sets.age.length!==profiles.length)return {error:'Visible pilgrim rows do not match saved profiles. Check the form and selected profiles.'};
let filled=0,skipped=0;
for(const k of Object.keys(sets)){
if(sets[k].length!==profiles.length){skipped+=profiles.length;continue;}
sets[k].forEach((e,i)=>{
const v=String(profiles[i][k]||'');
const placeholder=e.tagName==='SELECT'&&e.selectedOptions.length===1&&/^(select|choose)(?:\s.*)?$/i.test(e.selectedOptions[0].text.trim());
if(!v||(e.value&&!placeholder)){skipped++;return;}
let next=v;
if(e.tagName==='SELECT'){const opts=Array.from(e.options).filter(o=>!o.disabled&&(norm(o.text)===norm(v)||norm(o.value)===norm(v)));if(opts.length!==1){skipped++;return;}next=opts[0].value;}
e.value=next;if(e.value!==next){skipped++;return;}
e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}));
if(e.value===next)filled++;else skipped++;
});}
return {filled,skipped,notice:'Review every field; unsupported controls must be filled manually.'};
})