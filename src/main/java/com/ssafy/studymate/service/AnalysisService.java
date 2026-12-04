package com.ssafy.studymate.service;
import com.ssafy.studymate.common.ApiException;
import com.ssafy.studymate.domain.Models.StudyRecord;
import com.ssafy.studymate.dto.Responses.*;
import com.ssafy.studymate.mapper.StudyMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class AnalysisService {
    private final StudyMapper mapper;
    private final MemberService members;
    public AnalysisService(StudyMapper mapper,MemberService members) { this.mapper=mapper; this.members=members; }
    public Analysis analyze(long memberId,LocalDate from,LocalDate to) {
        long days=ChronoUnit.DAYS.between(from,to)+1;
        if(days<1 || days>366 || to.isAfter(LocalDate.now())) throw ApiException.badRequest("분석 기간은 오늘까지의 1~366일이어야 합니다.");
        return calculate(from,to,members.require(memberId).dailyGoalMinutes,mapper.analysis(memberId,from,to));
    }
    /** 집중도는 학습 시간 가중 평균. 달성률은 실제 비율, 점수는 100점 상한. */
    public Analysis calculate(LocalDate from,LocalDate to,int dailyGoal,List<StudyRecord> rows) {
        int days=(int)ChronoUnit.DAYS.between(from,to)+1;
        int total=rows.stream().mapToInt(r->r.minutes).sum(),goal=days*dailyGoal;
        double weighted=rows.stream().mapToDouble(r->r.minutes*r.focusLevel).sum();
        double rate=total*100.0/goal;
        Map<Long,Integer> totals=new TreeMap<>(); Map<Long,String> names=new HashMap<>();
        rows.forEach(r->{totals.merge(r.subjectId,r.minutes,Integer::sum); names.put(r.subjectId,r.subjectName);});
        List<SubjectMinutes> subjects=totals.entrySet().stream().map(e->new SubjectMinutes(e.getKey(),names.get(e.getKey()),e.getValue()))
            .sorted(Comparator.comparingInt(SubjectMinutes::minutes).reversed().thenComparing(SubjectMinutes::subjectId)).toList();
        long active=rows.stream().map(r->r.studyDate).distinct().count();
        List<String> advice=new ArrayList<>();
        if(total==0) advice.add("아직 기록이 없습니다. 오늘 25분 학습부터 시작해 보세요.");
        else {
            advice.add(rate>=100?"학습 목표를 달성했습니다. 꾸준한 복습을 이어가세요.":"목표까지 "+Math.max(0,goal-total)+"분 남았습니다. 짧은 학습 구간으로 나눠 보세요.");
            if(weighted/total<3) advice.add("집중도가 낮습니다. 25분 학습과 5분 휴식을 반복해 보세요.");
            if(active<days) advice.add("기록이 없는 날이 "+(days-active)+"일 있습니다. 짧게라도 꾸준히 기록해 보세요.");
        }
        return new Analysis(from,to,days,total,goal,round(rate),(int)Math.min(100,Math.round(rate)),
            total==0?0:round(weighted/total),round(weighted/5.0),active,subjects,advice);
    }
    private static double round(double n) { return Math.round(n*100.0)/100.0; }
}
