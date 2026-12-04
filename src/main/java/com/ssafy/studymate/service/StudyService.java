package com.ssafy.studymate.service;
import com.ssafy.studymate.common.*;
import com.ssafy.studymate.domain.Models.*;
import com.ssafy.studymate.dto.*;
import com.ssafy.studymate.mapper.StudyMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class StudyService {
    private final StudyMapper mapper;
    public StudyService(StudyMapper mapper) { this.mapper=mapper; }
    public List<Responses.Subject> subjects() { return mapper.subjects().stream().map(Responses.Subject::of).toList(); }
    private StudyRecord owned(long id,long memberId) {
        StudyRecord r=mapper.find(id);
        if(r==null) throw ApiException.notFound("학습 기록을 찾을 수 없습니다.");
        if(r.memberId!=memberId) throw ApiException.forbidden();
        return r;
    }
    public Responses.Study detail(long id,long memberId) { return Responses.Study.of(owned(id,memberId)); }
    public Responses.Page<Responses.Study> list(long memberId,LocalDate from,LocalDate to,int page,int size) {
        Paging p=Paging.of(page,size);
        if(from!=null && to!=null && from.isAfter(to)) throw ApiException.badRequest("시작일은 종료일보다 늦을 수 없습니다.");
        return new Responses.Page<>(mapper.list(memberId,from,to,p.size(),p.offset()).stream().map(Responses.Study::of).toList(),page,size,mapper.count(memberId,from,to));
    }
    private void fill(StudyRecord r,Requests.Study req) {
        if(mapper.subject(req.subjectId())==null) throw ApiException.notFound("존재하지 않는 학습 과목입니다.");
        r.subjectId=req.subjectId(); r.studyDate=req.studyDate(); r.minutes=req.minutes(); r.focusLevel=req.focusLevel(); r.memo=req.memo();
    }
    @Transactional public Responses.Study create(long memberId,Requests.Study req) {
        StudyRecord r=new StudyRecord(); r.memberId=memberId; fill(r,req); mapper.insert(r); return detail(r.id,memberId);
    }
    @Transactional public Responses.Study update(long id,long memberId,Requests.Study req) {
        StudyRecord r=owned(id,memberId); fill(r,req); if(mapper.update(r)!=1) throw ApiException.notFound("학습 기록을 찾을 수 없습니다."); return detail(id,memberId);
    }
    @Transactional public void delete(long id,long memberId) {
        owned(id,memberId); if(mapper.delete(id,memberId)!=1) throw ApiException.notFound("학습 기록을 찾을 수 없습니다.");
    }
}
