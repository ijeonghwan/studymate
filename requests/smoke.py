"""표준 라이브러리만 사용: python requests/smoke.py http://localhost:8080
테스트 회원을 만들고 기록을 검증한 뒤 해당 회원을 삭제합니다.
"""
import datetime, http.cookiejar, json, sys, urllib.request, urllib.error, uuid
base=(sys.argv[1] if len(sys.argv)>1 else 'http://localhost:8080').rstrip('/')
client=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
token=''
def request(method,path,body=None,expected=200):
    headers={'Content-Type':'application/json','X-CSRF-TOKEN':token}
    req=urllib.request.Request(base+path,None if body is None else json.dumps(body).encode(),headers,method=method)
    try:
        with client.open(req,timeout=15) as response:
            status=response.status;raw=response.read()
    except urllib.error.HTTPError as error:
        status=error.code;raw=error.read()
    assert status==expected, (method,path,status,raw.decode())
    return json.loads(raw) if raw else None
token=request('GET','/api/auth/csrf')['token']
name='smoke_'+uuid.uuid4().hex[:12]
request('POST','/api/members',{'username':name,'password':'sample-password','nickname':'Smoke Test','dailyGoalMinutes':60},201)
request('POST','/api/auth/login',{'username':name,'password':'sample-password'})
try:
    today=datetime.date.today().isoformat()
    record=request('POST','/api/study-records',{'subjectId':1,'studyDate':today,'minutes':90,'focusLevel':4,'memo':'smoke'},201)
    assert request('GET','/api/study-records')['total']==1
    analysis=request('GET',f'/api/study-analysis?from={today}&to={today}')
    assert analysis['achievementRate']==150 and analysis['score']==100 and analysis['effectiveMinutes']==72
    request('DELETE','/api/study-records/'+str(record['id']),expected=204)
finally:
    request('DELETE','/api/members/me',expected=204)
request('GET','/api/members/me',expected=401)
print('PASS: signup, session login, record CRUD, analysis, withdrawal, session revocation')
