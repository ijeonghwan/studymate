package com.ssafy.studymate.mapper;
import com.ssafy.studymate.domain.Models.*;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;
public interface StudyMapper {
    List<Subject> subjects();
    Subject subject(long id);
    StudyRecord find(long id);
    List<StudyRecord> list(@Param("memberId") long memberId,@Param("from") LocalDate from,@Param("to") LocalDate to,@Param("size") int size,@Param("offset") int offset);
    long count(@Param("memberId") long memberId,@Param("from") LocalDate from,@Param("to") LocalDate to);
    List<StudyRecord> analysis(@Param("memberId") long memberId,@Param("from") LocalDate from,@Param("to") LocalDate to);
    int insert(StudyRecord record);
    int update(StudyRecord record);
    int delete(@Param("id") long id,@Param("memberId") long memberId);
}
