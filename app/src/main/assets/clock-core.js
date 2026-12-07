/* Focus session and clock formatting adapted from ScreenClock (MIT), AlexWuYh.
 * Source: domain/focus/Focus.kt and domain/time/HourFormat.kt. See third-party notices.
 * Ported to JavaScript for Android 7; original sources accompany the app source. */
(function(root){
  'use strict';
  var Core={};
  Core.clamp=function(n,min,max){return Math.max(min,Math.min(max,n));};
  Core.normalizeFocusMinutes=function(n){return Core.clamp(Math.round(Number(n)||25),1,180);};
  Core.remaining=function(session,now){return Core.clamp(session.running?session.deadline-now:session.left,0,session.total);};
  Core.start=function(total,now){return {total:total,left:total,deadline:now+total,running:true,done:false};};
  Core.pause=function(s,now){var left=Core.remaining(s,now);return Object.assign({},s,{left:left,running:false,done:left<=0});};
  Core.resume=function(s,now){return Object.assign({},s,{deadline:now+s.left,running:s.left>0,done:s.left<=0});};
  Core.clockText=function(ms){var total=Math.ceil(Math.max(0,ms)/1000),h=Math.floor(total/3600),m=Math.floor(total%3600/60),s=total%60;return (h?h+':':'')+Core.pad(m)+':'+Core.pad(s);};
  Core.pad=function(n){return n<10?'0'+n:String(n);};
  Core.faceTime=function(hour,minute,use24){return {hour:Core.pad(use24?hour:(hour%12||12)),minute:Core.pad(minute),meridiem:use24?'':(hour<12?'AM':'PM')};};
  Core.deskAlarmVisible=function(when,now){return isFinite(when)&&when>now&&when-now<=7*60*60*1000;};
  Core.refreshDelay=function(page,running,now){return page==='stopwatch'&&running?100:Math.max(20,1000-now%1000);};
  Core.nextAlarm=function(a,now){now=Math.max(now,a.skipUntil||0);var d=new Date(now);d.setHours(a.hour,a.minute,0,0);for(var i=0;i<=7;i++){var weekday=(d.getDay()+6)%7;if(d.getTime()>now&&(!a.days||(a.days&(1<<weekday))))return d.getTime();d.setDate(d.getDate()+1);}return null;};
  Core.lapText=function(ms){var n=Math.floor(Math.max(0,ms)/10);return Core.pad(Math.floor(n/6000))+':'+Core.pad(Math.floor(n%6000/100))+'.'+Core.pad(n%100);};
  if(typeof module!=='undefined'&&module.exports)module.exports=Core;else root.ClockCore=Core;
})(this);

/* MIT License
Copyright (c) 2026 AlexWuYh
Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:
The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.
THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE. */
