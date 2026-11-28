(function fillPilgrims(data, doc=document, loc=location, topLevel=window.top===window.self) {
 if(!topLevel||loc.protocol!=='https:'||(loc.port&&loc.port!=='443')||!['ttdevasthanams.ap.gov.in','tirupatibalaji.ap.gov.in'].includes(loc.hostname))return {error:'Open the official TTD booking form first.'};
 const profiles=Array.isArray(data)?data:data?.profiles;
 const general=Array.isArray(data)?{}:(data?.general||{});
 const darshan={name:['fname','Name'],age:['age','Age'],gender:['gender','Gender'],idType:['photoIdType','Photo ID Proof'],idNumber:['idProofNumber','Photo Id Number']};
 const seva={name:['name','Name'],age:['age','Age'],gender:['gender','Gender'],idType:['idType','Photo ID Proof'],idNumber:['idNumber','Photo ID Number']};
 const generalSpecs={gothram:['pilgrimGothram','Gothram'],email:['pilgrimEmail','Email Address'],city:['pilgrimCity','City'],state:['pilgrimState','State'],country:['pilgrimCountry','Country'],pincode:['pilgrimPincode','Pincode']};
 const norm=s=>String(s||'').trim().toLowerCase().replace(/\s+/g,' ');
 const visible=e=>e.isConnected&&e.getClientRects().length>0&&doc.defaultView.getComputedStyle(e).visibility==='visible';
 const find=(root,spec)=>Array.from(root.querySelectorAll('input[name="'+spec[0]+'"]')).filter(e=>visible(e)&&(!e.hasAttribute('label')||norm(e.getAttribute('label'))===norm(spec[1])));
 const candidates=[];
 for(const scope of doc.querySelectorAll('[class*="_customerDetailsContainer"]'))if(find(scope,darshan.name).length)candidates.push({scope,specs:darshan,kind:'Sri PAT Darshan'});
 // Anchor each Seva form to its Gothram field. Nested layout wrappers can
 // contain the same form, so count each physical form only once.
 for(const anchor of find(doc,generalSpecs.gothram)){
   for(let scope=anchor.parentElement;scope;scope=scope.parentElement){
     if(find(scope,generalSpecs.gothram).length>1)break;
     if(!find(scope,seva.name).length)continue;
     if(!Object.values(generalSpecs).every(spec=>find(scope,spec).length===1))continue;
     candidates.push({scope,specs:seva,kind:'Seva'});
     break;
   }
 }
 if(!candidates.length)return {error:'No supported details form is visible. Wait until the pilgrim name and age fields appear, then tap AUTO FILL.'};
 if(candidates.length>1)return {error:'Multiple booking forms are visible. Open a single booking details form and try again.'};
 const {scope,specs,kind}=candidates[0],matches=(root,k)=>find(root,specs[k]);
 const names=matches(scope,'name'),keys=Object.keys(specs),rows=[];
 if(!Array.isArray(profiles)||!profiles.length||profiles.length>names.length||(kind!=='Seva'&&names.length!==profiles.length))return {error:'Visible person rows and saved profiles differ. Save exactly one profile per visible pilgrim or Gruhastha row.'};
 for(const name of names){
 let p=name.parentElement,row=null;
 while(p&&p!==scope){
 const fields=Object.fromEntries(keys.map(k=>[k,matches(p,k)]));
 if(keys.every(k=>fields[k].length===1)){row=Object.fromEntries(keys.map(k=>[k,fields[k][0]]));break;}
 if(keys.some(k=>fields[k].length>1))break;p=p.parentElement;
 }
 if(!row)return {error:'Could not uniquely identify the pilgrim row. Enter manually.'};rows.push(row);
 }
 if(new Set(rows.flatMap(r=>Object.values(r))).size!==rows.length*keys.length||keys.some(k=>matches(scope,k).length!==rows.length))return {error:'Ambiguous pilgrim rows. No details were filled.'};
 const idType=s=>{const n=norm(s);return ['aadhaar','aadhaar card','aadhar','aadhar card'].includes(n)?'aadhaar':n;};
 let filled=0,skipped=0;const notes=[];
 function setEmpty(e,v){
 if(!v||!visible(e)||e.disabled||e.readOnly||e.value||!['text','number','tel','email'].includes(e.type))return false;
 if(e.maxLength>=0&&v.length>e.maxLength)return false;
 const setter=Object.getOwnPropertyDescriptor(doc.defaultView.HTMLInputElement.prototype,'value')?.set;
 if(!setter)return false;setter.call(e,v);if(e.value!==v)return false;
 e.dispatchEvent(new doc.defaultView.Event('input',{bubbles:true}));e.dispatchEvent(new doc.defaultView.Event('change',{bubbles:true}));return e.isConnected&&e.value===v;
 }
 if(kind==='Seva'){
 for(const [k,spec] of Object.entries(generalSpecs)){
 const e=find(scope,spec)[0],v=String(general[k]||'').trim();
 if(!v){skipped++;notes.push('General Details: enter '+spec[1]+' manually.');continue;}
 if(k==='pincode'&&!/^\d{6}$/.test(v)){skipped++;notes.push('General Details: review six-digit Pincode.');continue;}
 if(k==='email'&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v)){skipped++;notes.push('General Details: review Email Address.');continue;}
 if(setEmpty(e,v))filled++;else{skipped++;if(e.value!==v)notes.push('General Details: review '+spec[1]+'.');}
 }
 }
 if(rows.length>profiles.length)notes.push('Enter details manually for Gruhastha rows '+(profiles.length+1)+' through '+rows.length+'.');
 for(let i=0;i<profiles.length;i++){
 const r=rows[i],p=profiles[i]||{},prefix=(kind==='Seva'?'Gruhastha ':'Pilgrim ')+(i+1)+': ';
 const n=String(p.name||'').trim(),a=String(p.age||'').trim();
 if(!n||!/^\d{1,3}$/.test(a)||Number(a)>120||(r.name.value&&norm(r.name.value)!==norm(n))||(r.age.value&&Number(r.age.value)!==Number(a))){skipped+=5;notes.push(prefix+'name or age conflicts with saved profile. Review manually.');continue;}
 for(const [k,v] of [['name',n],['age',a]]){if(setEmpty(r[k],v))filled++;else skipped++;}
 for(const [k,label] of [['gender','Gender'],['idType','Photo ID Proof']]){
 skipped++;if(!r[k].value)notes.push(prefix+'select '+label+' manually.');
 else if(p[k]&&(k==='idType'?idType(r[k].value)!==idType(p[k]):norm(r[k].value)!==norm(p[k])))notes.push(prefix+'review '+label+'; differs from saved choice.');
 }
 const id=String(p.idNumber||'').trim();
 if(!id){skipped++;continue;}
 if(r.idNumber.disabled||r.idNumber.readOnly||!r.idType.value){skipped++;notes.push(prefix+'select Photo ID Proof, then tap AUTO FILL again.');continue;}
 if(!p.idType||idType(r.idType.value)!==idType(p.idType)){skipped++;notes.push(prefix+'ID proof type differs. Enter ID manually.');continue;}
 if(!r.name.isConnected||!r.age.isConnected||norm(r.name.value)!==norm(n)||!r.age.value||Number(r.age.value)!==Number(a)){skipped++;notes.push(prefix+'review name and age before filling ID.');continue;}
 if(setEmpty(r.idNumber,id))filled++;else skipped++;
 }
 return {form:kind,filled,skipped,notice:notes.length?notes.join('\n'):'Review all fields. Existing values are not overwritten. Fill remaining fields manually.'};
})
