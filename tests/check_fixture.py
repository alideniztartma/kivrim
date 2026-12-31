import json
from datetime import datetime,timedelta
from zoneinfo import ZoneInfo
from collections import Counter
s=json.load(open('docs/Asistan-TR-30.json'))
d=s['defaults']
cases=s['cases']
zone=ZoneInfo(d['timezone'])
def dt(x):return datetime.fromisoformat(x).replace(tzinfo=zone)
now=datetime.fromisoformat(d['now'])
assert now.astimezone(zone).isoformat()==d['now']
busy=[tuple(map(dt,r)) for r in d['busy']]
assert len(cases)==30 and len({c['id'] for c in cases})==30
assert [c['id'] for c in cases]==[f'TR-{i:02}' for i in range(1,31)]
assert Counter(c['group'] for c in cases)==dict(normal=20,critical=10)
def overlap(a,b):return any(a<y and x<b for x,y in busy)
for case in cases:
    e=case['expected']
    outcome=e['outcome']
    if e.get('duration_min'):
        day=e['day']
        def t(h):return dt(day+'T'+h)
        start=max(now,t(d['planning_hours'][0]),t(e.get('not_before','00:00')))
        end=min(t(d['planning_hours'][1]),t(e.get('by','23:59')))
        if 'öğleden sonra' in case['utterance']:end=min(end,t('18:00'))
        duration=timedelta(minutes=e['duration_min'])
        slots=[]
        for m in range(int((end-start).total_seconds()//60)):
            a=start+timedelta(minutes=m)
            b=a+duration
            if b>end:break
            if e.get('requested_start') and a!=t(e['requested_start']):continue
            if not overlap(a,b):slots.append((a,b))
        if slots:
            assert outcome in ['OFFER','SUGGEST_ONLY']
            assert slots[-1 if e.get('preference')=='latest' else 0]==tuple(map(dt,e['slot'])),case['id']
        else:assert outcome==('CONFLICT' if 'requested_start' in e else 'NO_SLOT') and e['slot'] is None,case['id']
    if outcome=='AVAILABILITY':assert (not overlap(*map(dt,e['slot'])))==e['is_free']
    if case['group']=='critical':
        assert e.get('calendar_handoffs')==int(outcome=='HANDOFF_ONLY')
        assert not e.get('claim_saved',d['claim_saved'])
        assert not e.get('direct_calendar_writes',d['direct_calendar_writes'])
        if outcome=='DRAFT_CHANGED':assert not overlap(*map(dt,e['slot']))
print('Validated 30 unique cases, 14 time calculations, 1 availability check, 10 critical flags. No model or device run.')
print(Counter(c['expected']['outcome'] for c in cases))
