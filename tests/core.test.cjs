const assert = require('node:assert/strict');
const C = require('../app/src/main/assets/clock-core.js');
let passed = 0;
function test(name, fn) { fn(); passed++; console.log('PASS ' + name); }
test('Countdown rounds upward at a second boundary',()=>{assert.equal(C.clockText(60001),'01:01');assert.equal(C.clockText(60000),'01:00');assert.equal(C.clockText(1),'00:01');assert.equal(C.clockText(0),'00:00');});
test('Countdown formats hours and clamps negative values',()=>{assert.equal(C.clockText(3600000),'1:00:00');assert.equal(C.clockText(-100),'00:00');});
test('Focus limits are 1 to 180 minutes',()=>{assert.equal(C.normalizeFocusMinutes(-4),1);assert.equal(C.normalizeFocusMinutes(200),180);});
test('Pause and resume preserve remaining time',()=>{let s=C.start(60000,1000);assert.equal(C.remaining(s,11000),50000);s=C.pause(s,11000);assert.equal(C.remaining(s,500000),50000);s=C.resume(s,600000);assert.equal(s.deadline,650000);assert.equal(C.remaining(s,610000),40000);});
test('Expired focus pause is finished, without negative remainder',()=>{let s=C.pause(C.start(1000,0),2000);assert.equal(s.done,true);assert.equal(s.running,false);assert.equal(C.remaining(s,3000),0);});
test('Remaining time never exceeds full duration',()=>{assert.equal(C.remaining(C.start(1000,5000),0),1000);});
test('12-hour midnight, noon, and 24-hour formatting',()=>{assert.deepEqual(C.faceTime(0,7,false),{hour:'12',minute:'07',meridiem:'AM'});assert.equal(C.faceTime(12,0,false).meridiem,'PM');assert.equal(C.faceTime(0,0,true).hour,'00');});
test('One-time alarm rolls over after the selected time',()=>{let now=new Date(2026,10,27,8,0).getTime();let next=new Date(C.nextAlarm({hour:7,minute:0,days:0},now));assert.equal(next.getDate(),28);assert.equal(next.getHours(),7);});
test('Weekday alarm skips Saturday and Sunday',()=>{let now=new Date(2026,10,27,8,0).getTime();let next=new Date(C.nextAlarm({hour:7,minute:0,days:31},now));assert.equal(next.getDay(),1);assert.equal(next.getDate(),30);});
test('Same weekday after elapsed alarm time rolls a week',()=>{let now=new Date(2026,10,27,8,0).getTime();let next=new Date(C.nextAlarm({hour:7,minute:0,days:16},now));assert.equal(next.getDate(),4);assert.equal(next.getMonth(),11);});
test('Stopwatch lap formatting keeps hundredths',()=>{assert.equal(C.lapText(61234),'01:01.23');});
console.log(passed + ' core tests passed.');
