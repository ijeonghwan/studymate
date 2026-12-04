package com.ssafy.studymate.service;
import com.ssafy.studymate.common.ApiException;
import com.ssafy.studymate.domain.Models.Member;
import com.ssafy.studymate.dto.*;
import com.ssafy.studymate.mapper.MemberMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@Transactional(readOnly=true)
public class MemberService {
    private final MemberMapper mapper;
    private final PasswordEncoder encoder;
    private final String dummyHash;
    public MemberService(MemberMapper mapper,PasswordEncoder encoder) {
        this.mapper=mapper; this.encoder=encoder; this.dummyHash=encoder.encode("dummy-password-for-timing");
    }
    public Member require(long id) {
        Member m=mapper.findById(id);
        if(m==null) throw ApiException.notFound("회원을 찾을 수 없습니다.");
        return m;
    }
    @Transactional public Responses.Member signup(Requests.Signup req) {
        if(req.password().getBytes(StandardCharsets.UTF_8).length>72) throw ApiException.badRequest("비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.");
        String username=req.username().toLowerCase(Locale.ROOT);
        if(mapper.findByUsername(username)!=null) throw new ApiException(HttpStatus.CONFLICT,"USERNAME_TAKEN","이미 사용 중인 아이디입니다.");
        Member m=new Member(); m.username=username; m.passwordHash=encoder.encode(req.password());
        m.nickname=req.nickname().trim(); m.dailyGoalMinutes=req.dailyGoalMinutes(); mapper.insert(m);
        return Responses.Member.of(require(m.id));
    }
    public Responses.Member login(Requests.Login req) {
        Member m=mapper.findByUsername(req.username().toLowerCase(Locale.ROOT));
        boolean valid=req.password().getBytes(StandardCharsets.UTF_8).length<=72
            && encoder.matches(req.password(),m==null?dummyHash:m.passwordHash);
        if(m==null || !valid) throw new ApiException(HttpStatus.UNAUTHORIZED,"LOGIN_FAILED","아이디 또는 비밀번호가 올바르지 않습니다.");
        return Responses.Member.of(m);
    }
    public Responses.Member me(long id) { return Responses.Member.of(require(id)); }
    @Transactional public Responses.Member update(long id,Requests.Profile req) {
        Member m=require(id); m.nickname=req.nickname().trim(); m.dailyGoalMinutes=req.dailyGoalMinutes(); mapper.update(m);
        return Responses.Member.of(require(id));
    }
    @Transactional public void delete(long id) { require(id); mapper.delete(id); }
}
