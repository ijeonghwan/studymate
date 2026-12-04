package com.ssafy.studymate.mapper;
import com.ssafy.studymate.domain.Models.Member;
public interface MemberMapper {
    Member findById(long id);
    Member findByUsername(String username);
    int insert(Member member);
    int update(Member member);
    int delete(long id);
}
