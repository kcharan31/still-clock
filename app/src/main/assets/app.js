(function(){
'use strict';
var C=ClockCore,N=window.StillNative||null,$=function(id){return document.getElementById(id);},page='clock',desk=false,modalOpen=false,returnFocus=null,toastTimeout,quietTimeout,worldTick=-1;
var settings={theme:'moss',face:'flip',awake:true,brightness:35,ecoDesk:true,h24:true,seconds:true,vibrate:true,snooze:5,drift:true,standby:true,chargeStandby:false,orientation:'auto',autoUpdates:true};
var charging=false,autoDesk=false;
var state={alarms:[],worlds:['Europe/London','America/New_York','Asia/Tokyo'],focusMode:'focus',focusDurations:{focus:25,short:5,long:15},focus:null,focusCredited:0,stats:{day:'',millis:0,sessions:0},timer:null,timerDuration:300000,timerLabel:'Your timer',sw:{running:false,elapsed:0,started:0,laps:[]}};
var cityNames={'Asia/Kolkata':'Kolkata','Europe/London':'London','America/New_York':'New York','Asia/Tokyo':'Tokyo','Australia/Sydney':'Sydney','Asia/Dubai':'Dubai','Asia/Singapore':'Singapore','Europe/Paris':'Paris','America/Los_Angeles':'Los Angeles','Europe/Berlin':'Berlin','Asia/Hong_Kong':'Hong Kong','America/Chicago':'Chicago','Europe/Rome':'Rome','Asia/Bangkok':'Bangkok','Pacific/Auckland':'Auckland','America/Toronto':'Toronto','Asia/Seoul':'Seoul','Africa/Johannesburg':'Johannesburg','Pacific/Honolulu':'Honolulu','Asia/Kathmandu':'Kathmandu'};
var week=['Mon','Tue','Wed','Thu','Fri','Sat','Sun'];
function loadJSON(raw,fallback){try{return JSON.parse(raw)||fallback;}catch(e){return fallback;}}
function localGet(key,fallback){try{return loadJSON(localStorage.getItem(key),fallback);}catch(e){return fallback;}}
function boot(){
  var saved=N?loadJSON(N.getState(),{}):localGet('still-state',{});
  Object.keys(saved).forEach(function(k){state[k]=saved[k];});
  var p=N?loadJSON(N.getSettings(),{}):localGet('still-settings',{});Object.keys(p).forEach(function(k){settings[k]=p[k];});
  if(N)state.alarms=loadJSON(N.getAlarms(),[]);
  if(!state.focusDurations)state.focusDurations={focus:25,short:5,long:15};
  if(!state.sw)state.sw={running:false,elapsed:0,started:0,laps:[]};
  if(!state.stats)state.stats={day:'',millis:0,sessions:0};
  if(!Array.isArray(state.worlds))state.worlds=['Europe/London','America/New_York','Asia/Tokyo'];
  if(N&&state.sw.running&&mono()<state.sw.started){state.sw.running=false;state.sw.started=0;persist();}
  applySettings();bind();renderAlarms();renderWorlds();renderStats();tick();
  scheduleTick();window.StillApp={resume:resume,back:back,chargingChanged:chargingChanged,soundChanged:function(){toast('Alarm sound saved');if(modalOpen)openSettings();},snapshot:function(){return {state:state,settings:settings,page:page,desk:desk,charging:charging};}};
  document.addEventListener('visibilitychange',function(){clearTimeout(tickTimerId);if(!document.hidden){resume();scheduleTick();}});
  window.addEventListener('resize',function(){if(settings.face==='analog')drawAnalog(new Date());fitDeskTime();});
  if(!N)toast('Browser preview · background alarms require the Android app');
  resume();
  if(N&&N.isCharging)chargingChanged(N.isCharging());
}
function persist(){var text=JSON.stringify(state);try{if(N)N.putState(text);else localStorage.setItem('still-state',text);}catch(e){toast('Could not save. Keep this screen open.');}}
function saveSettings(){try{if(N)N.saveSettings(JSON.stringify(settings));else localStorage.setItem('still-settings',JSON.stringify(settings));}catch(e){toast('Settings could not be saved');}applySettings();}
function applySettings(){
  document.body.setAttribute('data-theme',settings.theme);['flip','digital','analog'].forEach(function(f){$(f+'-face').classList.toggle('hidden',settings.face!==f);});
  Array.prototype.forEach.call(document.querySelectorAll('[data-face]'),function(b){b.classList.toggle('selected',b.getAttribute('data-face')===settings.face);});
  $('clock-seconds').classList.toggle('hidden',!settings.seconds);$('clock-meridiem').classList.toggle('hidden',settings.h24);
  $('awake-status').innerHTML='<span class="live-dot"></span>'+ (settings.awake?'SCREEN STAYS ON':'SCREEN SLEEP ALLOWED');
  var zone='LOCAL TIME';try{var tz=Intl.DateTimeFormat().resolvedOptions().timeZone;zone=(cityNames[tz]||tz.split('/').pop().replace(/_/g,' ')).toUpperCase();}catch(e){}
  $('local-zone').textContent=zone;worldTick=-1;tick();
}
function icon(name){return '<svg aria-hidden="true"><use href="#i-'+name+'" xlink:href="#i-'+name+'"/></svg>';}
function escapeHTML(v){return String(v==null?'':v).replace(/[&<>"']/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c];});}
function toast(message){$('toast').textContent=message;$('toast').classList.add('show');clearTimeout(toastTimeout);toastTimeout=setTimeout(function(){$('toast').classList.remove('show');},4200);}
function dayKey(d){return d.getFullYear()+'-'+C.pad(d.getMonth()+1)+'-'+C.pad(d.getDate());}
function daily(){var key=dayKey(new Date());if(state.stats.day!==key){state.stats={day:key,millis:0,sessions:0};}}
function mono(){return N?Number(N.elapsed()):Date.now();}
function bind(){
  Array.prototype.forEach.call(document.querySelectorAll('[data-page]'),function(b){b.onclick=function(){go(b.getAttribute('data-page'));};});
  Array.prototype.forEach.call(document.querySelectorAll('[data-face]'),function(b){b.onclick=function(){settings.face=b.getAttribute('data-face');saveSettings();};});
  Array.prototype.forEach.call(document.querySelectorAll('[data-focus]'),function(b){b.onclick=function(){selectFocus(b.getAttribute('data-focus'));};});
  Array.prototype.forEach.call(document.querySelectorAll('[data-min]'),function(b){b.onclick=function(){if(state.timer&&state.timer.running&&!confirm('Replace the running timer?'))return;cancelNative('timer');state.timerDuration=Number(b.getAttribute('data-min'))*60000;state.timerLabel=b.textContent.replace(/[0-9]/g,'').trim();state.timer=null;persist();tick();};});
  $('brand').onclick=function(){go('clock');};$('settings-button').onclick=openSettings;$('desk-button').onclick=function(){setDesk(true);};$('exit-desk').onclick=function(e){e.stopPropagation();setDesk(false);};
  $('clock-hero').onclick=function(){if(desk)wakeDesk();};$('night-button').onclick=function(){settings.theme=settings.theme==='night'?'moss':'night';if(settings.theme==='night')settings.brightness=15;else settings.brightness=35;saveSettings();toast(settings.theme==='night'?'Night palette · dim display':'Day brightness restored');};
  $('next-alarm').onclick=function(){go('alarms');};$('next-alarm').onkeydown=function(e){if(e.key==='Enter')go('alarms');};$('add-world').onclick=openCities;
  $('standby-alarm').onclick=function(){go('alarms');};
  $('focus-settings').onclick=focusSettings;$('focus-toggle').onclick=toggleFocus;$('focus-reset').onclick=resetFocus;$('focus-next').onclick=nextFocus;
  $('timer-toggle').onclick=toggleTimer;$('timer-reset').onclick=resetTimer;$('timer-add').onclick=addMinute;$('edit-timer').onclick=timerSettings;
  $('add-alarm').onclick=function(){alarmEditor(null);};$('alarm-sound').onclick=openSettings;$('reliability-button').onclick=reliability;
    var historyButton=document.createElement('button');historyButton.className='text-button wide';historyButton.textContent='Alarm history';$('alarm-list').parentNode.appendChild(historyButton);historyButton.onclick=function(){var events=N&&N.alarmHistory?loadJSON(N.alarmHistory(),[]):[];modal('Alarm history',events.length?events.slice().reverse().map(function(e){return '<p class="dialog-note">'+escapeHTML(new Date(e.at).toLocaleString())+' · '+escapeHTML(e.kind)+'<br>'+escapeHTML(e.label||'Alarm')+'</p>';}).join(''):'<p class="dialog-note">No alarm events yet.</p>');};
  $('stopwatch-toggle').onclick=toggleStopwatch;$('stopwatch-reset').onclick=resetStopwatch;$('stopwatch-lap').onclick=lap;
  $('modal-close').onclick=closeModal;$('modal-backdrop').onclick=function(e){if(e.target===$('modal-backdrop'))closeModal();};
  document.addEventListener('keydown',function(e){if(e.key==='Escape')back();if(modalOpen&&e.key==='Tab'){var list=$('modal').querySelectorAll('button:not([disabled]),input,select,[tabindex="0"]');var first=list[0],last=list[list.length-1];if(e.shiftKey&&document.activeElement===first){e.preventDefault();last.focus();}else if(!e.shiftKey&&document.activeElement===last){e.preventDefault();first.focus();}}});
}
function go(next){if(desk)setDesk(false);page=next;Array.prototype.forEach.call(document.querySelectorAll('.page'),function(p){p.classList.toggle('active',p.id===page+'-page');});Array.prototype.forEach.call(document.querySelectorAll('[data-page]'),function(b){b.classList.toggle('active',b.getAttribute('data-page')===page);});window.scrollTo(0,0);if(page==='alarms')renderAlarms();if(page==='stopwatch')renderLaps();tick();}
function setDesk(on){if(on)go('clock');desk=on;if(!on)autoDesk=false;document.body.classList.toggle('desk',on);document.body.classList.toggle('standby',on&&settings.standby);document.body.classList.remove('desk-quiet');if(N&&N.deskMode)N.deskMode(on);window.scrollTo(0,0);renderNextAlarm();applyEconomy(new Date());if(on){wakeDesk();setTimeout(fitDeskTime,30);if(!N&&document.documentElement.requestFullscreen)document.documentElement.requestFullscreen().catch(function(){});}else{clearTimeout(quietTimeout);if(!N&&document.fullscreenElement&&document.exitFullscreen)document.exitFullscreen();}}
function fitDeskTime(){if(!desk)return;var element=$('desk-time'),hero=$('clock-hero'),style=getComputedStyle(hero),width=hero.clientWidth-parseFloat(style.paddingLeft)-parseFloat(style.paddingRight)-8,canvas=document.createElement('canvas'),ctx=canvas.getContext('2d');ctx.font='200 100px Roboto, "Segoe UI", Arial, sans-serif';var scale=ctx.measureText('00:00:00').width/100;var size=Math.min(window.innerHeight*.49,width/scale);element.style.fontSize=Math.floor(size)+'px';}
function chargingChanged(plugged){charging=!!plugged;if(settings.chargeStandby&&charging&&!desk&&!modalOpen){setDesk(true);autoDesk=true;}else if(!charging&&desk&&autoDesk)setDesk(false);}
function wakeDesk(){document.body.classList.remove('desk-quiet');clearTimeout(quietTimeout);quietTimeout=setTimeout(function(){if(desk)document.body.classList.add('desk-quiet');},5500);}
function back(){if(modalOpen)closeModal();else if(desk)setDesk(false);else if(page!=='clock')go('clock');else if(N)N.exit();}
function modal(title,html){returnFocus=document.activeElement;modalOpen=true;$('modal-title').textContent=title;$('modal-content').innerHTML=html;$('modal-backdrop').classList.remove('hidden');$('modal').scrollTop=0;$('modal-close').focus();}
function closeModal(){modalOpen=false;$('modal-backdrop').classList.add('hidden');if(returnFocus&&document.contains(returnFocus))returnFocus.focus();}
var lastSecond=-1;
var tickTimerId,quoteDay='',dateDay='',deskAlarmAt=0,lastDeskAlarmVisible=null;
function refreshDeskAlarm(now){var show=C.deskAlarmVisible(deskAlarmAt,now);if(show===lastDeskAlarmVisible)return;lastDeskAlarmVisible=show;$('standby-alarm').classList.toggle('hidden',!show);document.body.classList.toggle('desk-no-alarm',!show);if(desk)setTimeout(fitDeskTime,0);}
function scheduleTick(){clearTimeout(tickTimerId);if(document.hidden)return;tickTimerId=setTimeout(function(){tick(false);scheduleTick();},C.refreshDelay(page,!!(state.sw&&state.sw.running),Date.now()));}
function applyEconomy(d){document.body.classList.toggle('eco-night',desk&&settings.ecoDesk&&(d.getHours()>=22||d.getHours()<7));}
function tick(force){
  var now=Date.now(),d=new Date(now);
  if(force!==false)lastSecond=-1;
  if(Math.floor(now/1000)===lastSecond&&!(state.focus&&state.focus.running&&now>=state.focus.deadline)&&!(state.timer&&state.timer.running&&now>=state.timer.deadline)){if(page==='stopwatch')tickStopwatch();return;}
  if(Math.floor(now/1000)!==lastSecond){
    lastSecond=Math.floor(now/1000);var face=C.faceTime(d.getHours(),d.getMinutes(),settings.h24);
    $('flip-hour').textContent=face.hour;$('flip-minute').textContent=face.minute;$('digital-time').textContent=face.hour+':'+face.minute;
    $('clock-meridiem').textContent=face.meridiem;$('clock-seconds').textContent=C.pad(d.getSeconds());
    $('desk-time').textContent=face.hour+':'+face.minute+':'+C.pad(d.getSeconds());
    if(dateDay!==dayKey(d)||force!==false){dateDay=dayKey(d);$('clock-date').textContent=d.toLocaleDateString('en-GB',{weekday:'long',day:'numeric',month:'long'});
    $('standby-weekday').textContent=d.toLocaleDateString('en-GB',{weekday:'long'}).toUpperCase();$('standby-day').textContent=d.getDate();$('standby-month').textContent=d.toLocaleDateString('en-GB',{month:'long'}).toUpperCase();
    }
    if(quoteDay!==dayKey(d)||force!==false){quoteDay=dayKey(d);$('greeting').textContent=StillQuotes.dailyThought(d);}
    if(page==='clock'&&!desk&&settings.face==='analog')drawAnalog(d);
    if(worldTick!==Math.floor(now/60000)){worldTick=Math.floor(now/60000);if(page==='clock'&&!desk)renderWorlds();renderNextAlarm();applyEconomy(d);if(N&&N.refreshDisplay&&desk)N.refreshDisplay();if(desk&&settings.drift){var dx=(d.getMinutes()%3-1)*4,dy=(Math.floor(d.getMinutes()/3)%3-1)*4;document.body.style.setProperty('--drift-x',dx+'px');document.body.style.setProperty('--drift-y',dy+'px');}}
  }
  refreshDeskAlarm(now);tickFocus(now);tickTimer(now);if(page==='stopwatch')tickStopwatch();
}
function drawAnalog(d){
  var canvas=$('analog'),ctx=canvas.getContext('2d');if(!ctx)return;
  var styles=getComputedStyle(document.body),ink=styles.getPropertyValue('--ink').trim(),muted=styles.getPropertyValue('--muted').trim(),accent=styles.getPropertyValue('--accent').trim(),line=styles.getPropertyValue('--line').trim();
  ctx.clearRect(0,0,600,600);ctx.save();ctx.translate(300,300);ctx.lineCap='round';
  ctx.beginPath();ctx.strokeStyle=line;ctx.lineWidth=2;ctx.arc(0,0,282,0,Math.PI*2);ctx.stroke();
  for(var i=0;i<60;i++){var a=i*Math.PI/30;ctx.strokeStyle=i%5===0?muted:line;ctx.lineWidth=i%5===0?4:2;ctx.beginPath();ctx.moveTo(Math.sin(a)*(i%5===0?244:258),-Math.cos(a)*(i%5===0?244:258));ctx.lineTo(Math.sin(a)*268,-Math.cos(a)*268);ctx.stroke();}
  ctx.fillStyle=muted;ctx.textAlign='center';ctx.textBaseline='middle';ctx.font='26px sans-serif';for(var n=1;n<=12;n++){var angle=n*Math.PI/6;ctx.fillText(String(n),Math.sin(angle)*213,-Math.cos(angle)*213);}
  function hand(angle,length,width,color){ctx.save();ctx.rotate(angle);ctx.beginPath();ctx.strokeStyle=color;ctx.lineWidth=width;ctx.moveTo(0,14);ctx.lineTo(0,-length);ctx.stroke();ctx.restore();}
  hand((d.getHours()%12+d.getMinutes()/60)*Math.PI/6,130,12,ink);hand((d.getMinutes()+d.getSeconds()/60)*Math.PI/30,190,8,ink);
  if(settings.seconds)hand(d.getSeconds()*Math.PI/30,225,3,accent);
  ctx.beginPath();ctx.fillStyle=accent;ctx.arc(0,0,10,0,Math.PI*2);ctx.fill();ctx.restore();
}
function renderWorlds(){
  var html='';state.worlds.forEach(function(zone,index){try{var d=new Date(),f=new Intl.DateTimeFormat('en-GB',{timeZone:zone,hour:'2-digit',minute:'2-digit',hour12:false}),day=new Intl.DateTimeFormat('en-GB',{timeZone:zone,weekday:'short'}).format(d);html+='<div class="world-card"><span class="world-city">'+escapeHTML(cityNames[zone]||zone.split('/').pop())+'</span><span class="world-time">'+escapeHTML(f.format(d))+'</span><span class="world-day">'+escapeHTML(day)+' · '+escapeHTML(zone.split('/')[0])+'</span></div>';}catch(e){}});
  $('world-clocks').innerHTML=html||'<span class="empty-note">Add a city to see its time.</span>';
}
function openCities(){
  var html='<p class="dialog-note">Tap a city to add or remove it. Times follow daylight saving automatically.</p><div class="city-options">';
  Object.keys(cityNames).forEach(function(zone){html+='<button class="city-option" data-zone="'+zone+'"><span>'+cityNames[zone]+'</span><small>'+(state.worlds.indexOf(zone)>=0?'REMOVE':'ADD')+'</small></button>';});html+='</div>';modal('Time, elsewhere',html);
  Array.prototype.forEach.call(document.querySelectorAll('[data-zone]'),function(b){b.onclick=function(){var z=b.getAttribute('data-zone'),i=state.worlds.indexOf(z);if(i>=0)state.worlds.splice(i,1);else if(state.worlds.length<8)state.worlds.push(z);else{toast('Keep up to eight world clocks');return;}persist();renderWorlds();b.querySelector('small').textContent=state.worlds.indexOf(z)>=0?'REMOVE':'ADD';};});
}
function schedule(kind,end,label){if(!N)return true;try{var error=N.schedule(kind,end,label);if(error){toast(error);return false;}return true;}catch(e){toast('Unable to schedule. Check alarm permissions.');return false;}}
function cancelNative(kind){schedule(kind,0,'');}
function renderStats(){daily();var m=Math.floor(state.stats.millis/60000);$('focus-today').textContent=m>=60?Math.floor(m/60)+'h '+m%60+'m':m+' min';$('focus-count').textContent=state.stats.sessions;var n=state.stats.sessions%4;if(state.stats.sessions>0&&n===0)n=4;Array.prototype.forEach.call($('session-dots').children,function(dot,i){dot.classList.toggle('done',i<n);});}
function focusLength(){return C.normalizeFocusMinutes(state.focusDurations[state.focusMode])*60000;}
function creditFocus(now){if(!state.focus||state.focusMode!=='focus')return;daily();var elapsed=state.focus.total-C.remaining(state.focus,now),add=Math.max(0,elapsed-(state.focusCredited||0));state.stats.millis+=add;state.focusCredited=elapsed;}
function settleFocus(now){if(!state.focus||state.focus.done)return;creditFocus(now);state.focus=Object.assign({},state.focus,{running:false,left:0,done:true});if(state.focusMode==='focus'){daily();state.stats.sessions++;}persist();renderStats();if(!N)browserAlert(state.focusMode==='focus'?'Focus complete. Take a breath.':'Break complete. Ready for another?');}
function selectFocus(mode){
  if(state.focus&&state.focus.running&&!confirm('End this segment and switch modes?'))return;
  creditFocus(Date.now());cancelNative('focus');state.focusMode=mode;state.focus=null;state.focusCredited=0;persist();renderStats();tick();
}
function toggleFocus(){
  var now=Date.now(),f=state.focus;
  if(f&&f.running&&C.remaining(f,now)<=0){settleFocus(now);return;}
  if(!f||f.done){f=C.start(focusLength(),now);state.focusCredited=0;}
  else if(f.running){f=C.pause(f,now);cancelNative('focus');}
  else f=C.resume(f,now);
  if(f.running&&!schedule('focus',f.deadline,state.focusMode==='focus'?'Focus complete':'Break complete'))return;
  state.focus=f;persist();tick();
}
function resetFocus(){creditFocus(Date.now());cancelNative('focus');state.focus=null;state.focusCredited=0;persist();renderStats();tick();}
function nextFocus(){
  creditFocus(Date.now());cancelNative('focus');
  if(state.focusMode==='focus')state.focusMode=state.stats.sessions>0&&state.stats.sessions%4===0?'long':'short';else state.focusMode='focus';
  state.focus=null;state.focusCredited=0;persist();renderStats();tick();
}
function tickFocus(now){
  if(state.focus&&state.focus.running&&C.remaining(state.focus,now)<=0)settleFocus(now);
  if(page!=='focus')return;
  var f=state.focus,left=f?C.remaining(f,now):focusLength(),total=f?f.total:focusLength();
  var text=C.clockText(left);$('focus-time').textContent=text;$('focus-time').classList.toggle('long',text.length>5);
  $('focus-ring').style.strokeDashoffset=String(911.062*(1-left/total));
  Array.prototype.forEach.call(document.querySelectorAll('[data-focus]'),function(b){b.classList.toggle('selected',b.getAttribute('data-focus')===state.focusMode);});
  var done=f&&f.done,running=f&&f.running,label=done?'Begin again':running?'Pause':f?'Resume':state.focusMode==='focus'?'Begin focus':'Begin break';
  $('focus-toggle').innerHTML=icon(running?'pause':'play')+'<span>'+label+'</span>';
  $('focus-status').textContent=done?'BEAUTIFULLY DONE':running?(state.focusMode==='focus'?'IN YOUR FLOW':'TAKE YOUR TIME'):f?'TAKE A BREATH':state.focusMode==='focus'?'TIME TO FOCUS':'TIME TO REST';
  $('focus-note').textContent=done?'Tap skip for the next segment.':state.focusMode==='focus'?'Small steps. Meaningful work.':'Rest is part of the rhythm.';
}
function focusSettings(){
  modal('Your focus rhythm','<p class="dialog-note">Make the rhythm yours. Each duration can be 1–180 minutes.</p><div class="input-row"><label>Focus<input type="number" id="duration-focus" min="1" max="180" value="'+state.focusDurations.focus+'"></label><label>Short break<input type="number" id="duration-short" min="1" max="180" value="'+state.focusDurations.short+'"></label><label>Long break<input type="number" id="duration-long" min="1" max="180" value="'+state.focusDurations.long+'"></label></div><div class="modal-actions"><button id="save-focus" class="primary-button">Save rhythm</button></div>');
  $('save-focus').onclick=function(){if(state.focus&&state.focus.running&&!confirm('Reset the current segment with these durations?'))return;creditFocus(Date.now());cancelNative('focus');['focus','short','long'].forEach(function(mode){state.focusDurations[mode]=C.normalizeFocusMinutes($('duration-'+mode).value);});state.focus=null;state.focusCredited=0;persist();closeModal();renderStats();tick();};
}
function toggleTimer(){
  var now=Date.now(),t=state.timer;
  if(!t||t.done)t=C.start(state.timerDuration,now);else if(t.running){t=C.pause(t,now);cancelNative('timer');}else t=C.resume(t,now);
  if(t.running&&!schedule('timer',t.deadline,state.timerLabel||'Timer complete'))return;
  state.timer=t;persist();tick();
}
function resetTimer(){cancelNative('timer');state.timer=null;persist();tick();}
function tickTimer(now){
  var t=state.timer;
  if(t&&t.running&&C.remaining(t,now)<=0){state.timer=Object.assign({},t,{left:0,running:false,done:true});persist();if(!N)browserAlert('Timer complete');t=state.timer;}
  if(page!=='timer')return;
  var left=t?C.remaining(t,now):state.timerDuration,total=t?t.total:state.timerDuration,text=C.clockText(left);
  $('timer-time').textContent=text;$('timer-time').classList.toggle('long',text.length>5);$('timer-ring').style.strokeDashoffset=String(911.062*(1-left/total));
  $('timer-label').textContent=(state.timerLabel||'Your timer').toUpperCase();$('timer-status').textContent=t&&t.done?'Your moment is here.':t&&t.running?'One second at a time.':t?'Paused. No rush.':'Ready when you are.';
  $('timer-toggle').innerHTML=icon(t&&t.running?'pause':'play')+'<span>'+(t&&t.running?'Pause':t&&!t.done?'Resume':t&&t.done?'Again':'Start timer')+'</span>';
}
function addMinute(){
  var t=state.timer,now=Date.now();if(t&&!t.done){var left=C.remaining(t,now)+60000,newTimer=Object.assign({},t,{total:t.total+60000,left:left,deadline:now+left});if(t.running&&!schedule('timer',newTimer.deadline,state.timerLabel))return;state.timer=newTimer;}else{state.timerDuration=Math.min(86399000,state.timerDuration+60000);state.timer=null;}persist();tick();
}
function timerSettings(){
  var sec=Math.floor(state.timerDuration/1000),h=Math.floor(sec/3600),m=Math.floor(sec%3600/60),s=sec%60;
  modal('Set a timer','<label class="field-label" for="timer-name">A NAME FOR THIS MOMENT</label><input id="timer-name" type="text" maxlength="50" value="'+escapeHTML(state.timerLabel)+'"><label class="field-label">DURATION</label><div class="input-row"><label>Hours<input id="timer-hours" type="number" min="0" max="23" value="'+h+'"></label><label>Minutes<input id="timer-minutes" type="number" min="0" max="59" value="'+m+'"></label><label>Seconds<input id="timer-seconds" type="number" min="0" max="59" value="'+s+'"></label></div><div class="modal-actions"><button class="primary-button" id="save-timer">Set timer</button></div>');
  $('save-timer').onclick=function(){var h=C.clamp(Math.floor(Number($('timer-hours').value)||0),0,23),m=C.clamp(Math.floor(Number($('timer-minutes').value)||0),0,59),s=C.clamp(Math.floor(Number($('timer-seconds').value)||0),0,59),duration=(h*3600+m*60+s)*1000;if(duration<=0){toast('Choose at least one second');return;}if(state.timer&&state.timer.running&&!confirm('Replace the running timer?'))return;cancelNative('timer');state.timerDuration=duration;state.timerLabel=$('timer-name').value.trim()||'Your timer';state.timer=null;persist();closeModal();tick();};
}
function swElapsed(){var sw=state.sw;return sw.elapsed+(sw.running?Math.max(0,mono()-sw.started):0);}
function toggleStopwatch(){var sw=state.sw;if(sw.running){sw.elapsed=swElapsed();sw.running=false;}else{sw.started=mono();sw.running=true;}persist();tickStopwatch();}
function resetStopwatch(){if(state.sw.running&&!confirm('Reset this running stopwatch and its laps?'))return;state.sw={running:false,elapsed:0,started:0,laps:[]};persist();renderLaps();tickStopwatch();}
function tickStopwatch(){var t=C.lapText(swElapsed()),parts=t.split('.');$('stopwatch-time').textContent=parts[0];$('stopwatch-fraction').textContent='.'+parts[1];$('stopwatch-state').textContent=state.sw.running?'RUNNING':state.sw.elapsed?'PAUSED':'READY';$('stopwatch-toggle').innerHTML=icon(state.sw.running?'pause':'play')+'<span>'+(state.sw.running?'Pause':state.sw.elapsed?'Resume':'Start')+'</span>';$('stopwatch-lap').disabled=!state.sw.running;}
function lap(){if(!state.sw.running)return;var elapsed=swElapsed(),list=state.sw.laps,previous=list.length?list[list.length-1].elapsed:0;list.push({elapsed:elapsed,split:elapsed-previous});persist();renderLaps();}
function renderLaps(){
  var list=state.sw.laps;$('lap-total').textContent=list.length+' RECORDED';if(!list.length){$('lap-list').innerHTML='<p class="empty-note">Start moving. Your laps will land here.</p>';return;}
  var min=Infinity,max=0;list.forEach(function(l){min=Math.min(min,l.split);max=Math.max(max,l.split);});var html='';
  for(var i=list.length-1;i>=0;i--){var l=list[i];html+='<div class="lap-row '+(list.length>1?(l.split===min?'fast':l.split===max?'slow':''):'')+'"><span class="lap-number">LAP '+C.pad(i+1)+'</span><span class="lap-split">'+C.lapText(l.split)+'</span><span class="lap-total">'+C.lapText(l.elapsed)+'</span></div>';}$('lap-list').innerHTML=html;
}
function alarmTime(a){var f=C.faceTime(a.hour,a.minute,settings.h24);return f.hour+':'+f.minute+(f.meridiem?' '+f.meridiem:'');}
function alarmDays(mask){if(!mask)return 'One time';if(mask===127)return 'Every day';if(mask===31)return 'Weekdays';if(mask===96)return 'Weekends';return week.filter(function(w,i){return mask&(1<<i);}).join(' · ');}
function renderNextAlarm(){
  var soonest=null,now=Date.now();state.alarms.forEach(function(a){if(a.enabled){var when=C.nextAlarm(a,now);if(!soonest||when<soonest.when)soonest={a:a,when:when};}});
  deskAlarmAt=soonest?soonest.when:0;refreshDeskAlarm(now);
  if(!soonest){$('next-alarm-text').textContent='A clear morning. Set an alarm.';$('standby-alarm-time').textContent='All clear';$('standby-alarm-label').textContent='Set your own rhythm';return;}
  var d=new Date(soonest.when),tomorrow=new Date(now+86400000),day=dayKey(d)===dayKey(new Date())?'Today':dayKey(d)===dayKey(tomorrow)?'Tomorrow':d.toLocaleDateString('en-GB',{weekday:'short'});
  $('next-alarm-text').textContent=day+' · '+alarmTime(soonest.a)+' · '+(soonest.a.label||'Alarm');
  $('standby-alarm-time').textContent=alarmTime(soonest.a);$('standby-alarm-label').textContent=day+' · '+(soonest.a.label||'Alarm');
}
function saveAlarms(){
  var success=true;if(N){var error=N.saveAlarms(JSON.stringify(state.alarms));state.alarms=loadJSON(N.getAlarms(),[]);if(error){success=false;toast(error);}}
  persist();renderAlarms();renderNextAlarm();return success;
}
function renderAlarms(){
  if(!state.alarms.length){$('alarm-list').innerHTML='<div class="empty-state"><div class="empty-art">'+icon('alarm')+'</div><h3>A gentler start.</h3><p>No alarms yet. Give tomorrow<br>something to look forward to.</p><button class="primary-button" id="first-alarm">'+icon('plus')+'Create an alarm</button></div>';$('first-alarm').onclick=function(){alarmEditor(null);};return;}
  var sorted=state.alarms.slice().sort(function(a,b){return a.hour*60+a.minute-b.hour*60-b.minute;}),html='';
  sorted.forEach(function(a){var f=C.faceTime(a.hour,a.minute,settings.h24);html+='<div class="alarm-card '+(a.enabled?'':'off')+'"><button class="alarm-main" data-edit-alarm="'+a.id+'" aria-label="Edit '+escapeHTML(a.label||'alarm')+' at '+alarmTime(a)+'"><span class="alarm-time">'+f.hour+':'+f.minute+(f.meridiem?'<small>'+f.meridiem+'</small>':'')+'</span><span class="alarm-label">'+escapeHTML(a.label||'Alarm')+'</span><span class="alarm-days">'+alarmDays(a.days)+'</span></button><button class="switch '+(a.enabled?'on':'')+'" role="switch" aria-checked="'+a.enabled+'" aria-label="Enable '+escapeHTML(a.label||'alarm')+'" data-toggle-alarm="'+a.id+'"></button></div>';});$('alarm-list').innerHTML=html;
  Array.prototype.forEach.call(document.querySelectorAll('[data-edit-alarm]'),function(b){b.onclick=function(){alarmEditor(Number(b.getAttribute('data-edit-alarm')));};});
  Array.prototype.forEach.call(document.querySelectorAll('[data-toggle-alarm]'),function(b){b.onclick=function(){var id=Number(b.getAttribute('data-toggle-alarm'));state.alarms.forEach(function(a){if(a.id===id)a.enabled=!a.enabled;});saveAlarms();};});
}
function alarmEditor(id){
  var a=null;state.alarms.forEach(function(item){if(item.id===id)a=item;});var fresh=!a;if(!a)a={hour:7,minute:0,label:'',days:0,enabled:true};var mask=a.days;
  var html='<label class="field-label" for="alarm-time-input">YOUR TIME</label><input id="alarm-time-input" type="time" value="'+C.pad(a.hour)+':'+C.pad(a.minute)+'"><label class="field-label" for="alarm-name-input">LABEL</label><input id="alarm-name-input" type="text" maxlength="50" placeholder="A fresh start" value="'+escapeHTML(a.label)+'"><label class="field-label">REPEAT · LEAVE EMPTY FOR ONE TIME</label><div class="days-picker">';
  week.forEach(function(w,i){html+='<button data-day="'+i+'" class="'+(mask&(1<<i)?'selected':'')+'" aria-pressed="'+!!(mask&(1<<i))+'" aria-label="'+w+'">'+w.charAt(0)+'</button>';});html+='</div>'+alarmOptions(a)+'<p class="dialog-note">'+(N?'The phone must be powered on. Alarm volume and MIUI battery settings affect whether you hear it.':'Preview only. Install the Android APK for background alarms.')+'</p><div class="modal-actions">'+(!fresh?'<button class="danger-button" id="delete-alarm" aria-label="Delete alarm">'+icon('trash')+'</button>':'')+'<button id="save-alarm" class="primary-button">'+icon('check')+'Save alarm</button></div>';
  modal(fresh?'A new beginning':'Edit your alarm',html);
    $('preview-alarm').onclick=function(){var preview=Object.assign({},a);readAlarmOptions(preview);if(N&&N.previewAlarm)N.previewAlarm(JSON.stringify(preview));else toast('Sound and challenge preview runs in the Android app');};
    if(!fresh)$('skip-alarm').onclick=function(){a.skipUntil=C.nextAlarm(a,Date.now());saveAlarms();closeModal();toast('Next occurrence skipped');};
  Array.prototype.forEach.call(document.querySelectorAll('[data-day]'),function(b){b.onclick=function(){var bit=1<<Number(b.getAttribute('data-day'));mask^=bit;b.classList.toggle('selected',!!(mask&bit));b.setAttribute('aria-pressed',String(!!(mask&bit)));};});
  $('save-alarm').onclick=function(){var parts=$('alarm-time-input').value.split(':'),hour=Number(parts[0]),minute=Number(parts[1]);if(parts.length!==2||!isFinite(hour)||!isFinite(minute)||hour<0||hour>23||minute<0||minute>59){toast('Choose a valid time');return;}if(fresh){var max=0;state.alarms.forEach(function(a){max=Math.max(max,a.id);});a.id=max+1;state.alarms.push(a);}a.hour=hour;a.minute=minute;a.label=$('alarm-name-input').value.trim()||'Alarm';a.days=mask;a.enabled=true;a.skipUntil=0;readAlarmOptions(a);var saved=saveAlarms();closeModal();if(saved){var left=C.nextAlarm(a,Date.now())-Date.now();toast('Alarm set · '+(left<3600000?Math.ceil(left/60000)+' minutes':Math.floor(left/3600000)+'h '+Math.ceil(left%3600000/60000)+'m')+' from now');}};
  if(!fresh)$('delete-alarm').onclick=function(){if(!confirm('Delete this alarm?'))return;state.alarms=state.alarms.filter(function(item){return item.id!==id;});saveAlarms();closeModal();toast('Alarm deleted');};
}

function alarmOptions(a){
 function select(id,label,items,value){return '<label class="field-label" for="'+id+'">'+label+'</label><select id="'+id+'">'+items.map(function(item){return '<option value="'+escapeHTML(String(item[0]))+'"'+(String(item[0])===String(value)?' selected':'')+'>'+escapeHTML(item[1])+'</option>';}).join('')+'</select>';}
 var tones=[['','Use sound from Settings']];if(N&&N.alarmTones)loadJSON(N.alarmTones(),[]).forEach(function(t){tones.push([t.uri,t.name]);});
 var html=select('alarm-tone','SOUND',tones,a.tone||'');
 html+='<label class="field-label" for="alarm-volume">SOUND LEVEL · RELATIVE TO PHONE ALARM VOLUME</label><input id="alarm-volume" type="range" min="10" max="100" value="'+(a.volume||100)+'">';
 html+=select('alarm-ramp','GRADUAL VOLUME',[[0,'Off'],[10,'10 seconds'],[30,'30 seconds'],[60,'60 seconds']],a.ramp||0);
 html+=select('alarm-vibrate','VIBRATION',[[1,'On'],[0,'Off']],a.vibrate===false?0:1);
 html+=select('alarm-snooze','SNOOZE LENGTH',[[1,'1 minute'],[5,'5 minutes'],[10,'10 minutes'],[15,'15 minutes'],[30,'30 minutes']],a.snooze||settings.snooze);
 html+=select('alarm-limit','SNOOZE LIMIT',[[0,'No snooze'],[1,'Once'],[3,'3 times'],[5,'5 times'],[-1,'Unlimited']],a.snoozeLimit==null?3:a.snoozeLimit);
 html+=select('alarm-mission','DISMISS CHALLENGE', [['none','Simple dismiss'],['math','Math'],['typing','Typing'],['memory','Memory sequence']],a.mission||'none');
 html+=select('alarm-difficulty','DIFFICULTY',[[1,'Easy'],[2,'Medium'],[3,'Hard']],a.difficulty||1);
 html+=select('alarm-rounds','CHALLENGE ROUNDS',[[1,'1 round'],[3,'3 rounds'],[5,'5 rounds']],a.rounds||1);
 html+=select('alarm-check','WAKE-UP CHECK AFTER DISMISS',[[0,'Off'],[1,'After 1 minute'],[3,'After 3 minutes'],[5,'After 5 minutes'],[10,'After 10 minutes']],a.wakeCheck||0);
 html+=select('alarm-timeout','MAXIMUM RING DURATION',[[1,'1 minute'],[5,'5 minutes'],[10,'10 minutes'],[30,'30 minutes'],[60,'60 minutes']],a.timeout||10);
 html+='<button class="outline-button wide" id="preview-alarm" style="margin-top:16px">Preview sound & challenge · 7 seconds</button>';
 if(a.id)html+='<button class="text-button wide" id="skip-alarm">Skip next occurrence</button>';
 return html;
}
function readAlarmOptions(a){['tone','volume','ramp','vibrate','snooze','limit','mission','difficulty','rounds','check','timeout'].forEach(function(key){var value=$('alarm-'+key).value;a[key==='limit'?'snoozeLimit':key==='check'?'wakeCheck':key]=key==='tone'||key==='mission'?value:key==='vibrate'?value==='1':Number(value);});}

function switchRow(key,title,description){return '<div class="setting-row"><span>'+title+(description?'<small>'+description+'</small>':'')+'</span><button class="switch '+(settings[key]?'on':'')+'" data-setting="'+key+'" role="switch" aria-checked="'+!!settings[key]+'" aria-label="'+title+'"></button></div>';}
function openSettings(){
  var html='<p class="setting-group-title">MAKE IT FEEL LIKE YOU</p><div class="theme-swatches">';[{id:'moss',name:'Moss',color:'#d9e6a5'},{id:'paper',name:'Paper',color:'#d9d2bf'},{id:'ember',name:'Ember',color:'#eeb58d'},{id:'night',name:'Night',color:'#6d694b'}].forEach(function(t){html+='<button class="theme-swatch '+(settings.theme===t.id?'selected':'')+'" data-theme-choice="'+t.id+'"><i style="background:'+t.color+'"></i>'+t.name+'</button>';});html+='</div>';
  html+=switchRow('ecoDesk','Low-power desk mode','Caps brightness at 10%, or 3% from 22:00–07:00. Screen remains on.');html+=switchRow('awake','Keep screen awake','While Still Clock is open, on battery or charging.');html+=switchRow('h24','24-hour time','Use 00:00–23:59.');html+=switchRow('seconds','Show seconds','Also shows the second hand on the analog face.');html+=switchRow('drift','Gentle pixel shift','Moves the clock slightly each minute in desk mode.');
  html+='<p class="setting-group-title">LANDSCAPE & STANDBY</p>'+switchRow('standby','StandBy-style landscape','Show next alarm beside the clock in landscape.')+switchRow('chargeStandby','StandBy while charging','Enter desk mode while charging with this app open.');
  html+='<div class="setting-row"><span>Normal screen orientation<small>Full-screen desk mode always uses landscape.</small></span><select id="screen-orientation" aria-label="Screen orientation" style="width:130px"><option value="auto">Follow phone</option><option value="portrait">Portrait</option><option value="landscape">Landscape</option></select></div>';
  html+='<div class="setting-row"><span>Display brightness<small>Only changes this app’s window.</small></span><strong id="brightness-value">'+settings.brightness+'%</strong></div><input id="brightness" aria-label="Display brightness" type="range" min="2" max="100" value="'+settings.brightness+'">';
  html+='<p class="setting-group-title">ALARM & TIMER SOUND</p>'+switchRow('vibrate','Vibration','Vibrate when alarms or countdowns finish.');html+='<div class="setting-row"><span>Snooze length</span><select id="snooze-length" aria-label="Snooze duration" style="width:110px"><option value="5">5 min</option><option value="10">10 min</option><option value="15">15 min</option></select></div>';
  var sound=N?N.soundName():'Default alarm sound';html+='<button class="setting-row wide" id="choose-sound"><span>Alarm sound<small>'+escapeHTML(sound)+'</small></span>'+icon('arrow')+'</button><button class="outline-button wide" id="test-sound" style="margin-top:16px">'+icon('volume')+'Test sound · 7 seconds</button>';
  var version=N&&N.version?N.version():'1.3.1';
  html+='<p class="setting-group-title">APP UPDATES</p>'+switchRow('autoUpdates','Check automatically','Check GitHub once a day while the app is open.');
  html+='<button class="outline-button wide" id="check-updates">Check for updates</button><button class="text-button wide" id="install-update">Install downloaded update</button><button class="text-button wide" id="source-repository">View public source on GitHub</button>';
  html+='<p class="setting-group-title">MADE TO BE QUIET</p><p class="dialog-note">Still Clock '+escapeHTML(version)+' · Clock tools work offline. GitHub is contacted only for update checks and downloads. No ads, accounts or tracking.<br>Built for Android 7 and newer. Focus logic adapted from ScreenClock by AlexWuYh (MIT).</p><button class="outline-button wide" id="setup-settings">Alarm reliability & phone settings</button>';
  modal('Your kind of time',html);$('snooze-length').value=String(settings.snooze);$('screen-orientation').value=settings.orientation;
  Array.prototype.forEach.call(document.querySelectorAll('[data-setting]'),function(b){b.onclick=function(){var k=b.getAttribute('data-setting');settings[k]=!settings[k];b.classList.toggle('on',settings[k]);b.setAttribute('aria-checked',String(settings[k]));saveSettings();if(k==='h24')renderAlarms();};});
  Array.prototype.forEach.call(document.querySelectorAll('[data-theme-choice]'),function(b){b.onclick=function(){settings.theme=b.getAttribute('data-theme-choice');saveSettings();Array.prototype.forEach.call(document.querySelectorAll('[data-theme-choice]'),function(x){x.classList.toggle('selected',x===b);});};});
  $('brightness').oninput=function(){settings.brightness=Number(this.value);$('brightness-value').textContent=this.value+'%';saveSettings();};$('snooze-length').onchange=function(){settings.snooze=Number(this.value);saveSettings();};
  $('screen-orientation').onchange=function(){settings.orientation=this.value;saveSettings();};
  $('check-updates').onclick=function(){if(N&&N.checkUpdates)N.checkUpdates();else toast('GitHub update checks are available in the Android app');};
  $('install-update').onclick=function(){if(N&&N.installUpdate)N.installUpdate();else toast('Install updates from the Android app');};
  $('source-repository').onclick=function(){if(N&&N.openRepository)N.openRepository();else toast('github.com/kcharan31/still-clock');};
  $('choose-sound').onclick=function(){if(N)N.pickSound();else toast('Choose a system ringtone in the Android app');};$('test-sound').onclick=function(){if(N)N.testSound();else browserAlert('Sound check');};$('setup-settings').onclick=reliability;
}
function reliability(){
  modal('Let your alarms through','<p class="dialog-note">On this Redmi Note 4, MIUI may stop apps in the background. Set these once:</p><ol class="dialog-note"><li><b>Security → Permissions → Autostart:</b> allow Still Clock.</li><li><b>Settings → Battery & performance → Manage apps’ battery usage:</b> choose Still Clock → No restrictions. The menu may instead be called Battery saver.</li><li><b>Settings → Notifications:</b> allow Still Clock notifications and lock-screen notifications.</li><li>Turn up <b>Alarm volume</b>. Check Do Not Disturb allows alarms.</li></ol><p class="dialog-note">Alarms cannot ring while the phone is powered off. Force-stopping the app cancels its alarms until it is opened again. A screen-awake clock uses more battery; keep the phone ventilated and use a comfortable brightness.</p><div class="modal-actions"><button class="primary-button" id="open-app-settings">Open app settings</button></div>');$('open-app-settings').onclick=function(){if(N)N.alarmSettings();else toast('Phone settings are available in the Android app');};
}
function browserAlert(text){toast(text);try{var AudioContext=window.AudioContext||window.webkitAudioContext;if(!AudioContext)return;var ac=new AudioContext(),osc=ac.createOscillator(),gain=ac.createGain();osc.connect(gain);gain.connect(ac.destination);osc.frequency.value=660;gain.gain.value=.1;osc.start();gain.gain.exponentialRampToValueAtTime(.001,ac.currentTime+.7);osc.stop(ac.currentTime+.8);osc.onended=function(){ac.close();};}catch(e){}}
function resume(){
  if(N){state.alarms=loadJSON(N.getAlarms(),[]);var events=loadJSON(N.takeEvents(),[]);events.forEach(function(event){if(event.kind==='focus'&&state.focus&&state.focus.running&&state.focus.deadline<=event.at+1000)settleFocus(event.at);if(event.kind==='timer'&&state.timer&&state.timer.running&&state.timer.deadline<=event.at+1000){state.timer=Object.assign({},state.timer,{running:false,done:true,left:0});persist();}toast(event.label||'Time is yours');});renderAlarms();}
  renderStats();renderNextAlarm();worldTick=-1;tick();
  if(N&&N.isCharging)chargingChanged(N.isCharging());
}
boot();
})();
