package com.ssafy.studymate.service;
import com.ssafy.studymate.common.*;
import com.ssafy.studymate.domain.Models.*;
import com.ssafy.studymate.dto.*;
import com.ssafy.studymate.mapper.CommunityMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class CommunityService {
    private final CommunityMapper mapper;
    public CommunityService(CommunityMapper mapper) { this.mapper=mapper; }
    private Post requirePost(long id) { Post p=mapper.post(id); if(p==null) throw ApiException.notFound("게시글을 찾을 수 없습니다."); return p; }
    private Comment requireComment(long postId,long id) {
        Comment c=mapper.comment(id); if(c==null || c.postId!=postId) throw ApiException.notFound("댓글을 찾을 수 없습니다."); return c;
    }
    private void owner(long actual,long expected) { if(actual!=expected) throw ApiException.forbidden(); }
    public Responses.Post post(long id) { return Responses.Post.of(requirePost(id)); }
    public Responses.Page<Responses.Post> posts(int page,int size) {
        Paging p=Paging.of(page,size);
        return new Responses.Page<>(mapper.posts(size,p.offset()).stream().map(Responses.Post::of).toList(),page,size,mapper.countPosts());
    }
    @Transactional public Responses.Post createPost(long memberId,Requests.Post req) {
        Post p=new Post(); p.memberId=memberId; p.title=req.title().trim(); p.content=req.content(); mapper.insertPost(p); return post(p.id);
    }
    @Transactional public Responses.Post updatePost(long id,long memberId,Requests.Post req) {
        Post p=requirePost(id); owner(p.memberId,memberId); p.title=req.title().trim(); p.content=req.content();
        if(mapper.updatePost(p)!=1) throw ApiException.notFound("게시글을 찾을 수 없습니다."); return post(id);
    }
    @Transactional public void deletePost(long id,long memberId) { owner(requirePost(id).memberId,memberId); mapper.deletePost(id,memberId); }
    public Responses.Page<Responses.Comment> comments(long postId,int page,int size) {
        requirePost(postId); Paging p=Paging.of(page,size);
        return new Responses.Page<>(mapper.comments(postId,size,p.offset()).stream().map(Responses.Comment::of).toList(),page,size,mapper.countComments(postId));
    }
    @Transactional public Responses.Comment createComment(long postId,long memberId,Requests.Comment req) {
        requirePost(postId); Comment c=new Comment(); c.postId=postId; c.memberId=memberId; c.content=req.content(); mapper.insertComment(c);
        return Responses.Comment.of(requireComment(postId,c.id));
    }
    public Responses.Comment comment(long postId,long id) { return Responses.Comment.of(requireComment(postId,id)); }
    @Transactional public Responses.Comment updateComment(long postId,long id,long memberId,Requests.Comment req) {
        Comment c=requireComment(postId,id); owner(c.memberId,memberId); c.content=req.content();
        if(mapper.updateComment(c)!=1) throw ApiException.notFound("댓글을 찾을 수 없습니다."); return comment(postId,id);
    }
    @Transactional public void deleteComment(long postId,long id,long memberId) { owner(requireComment(postId,id).memberId,memberId); mapper.deleteComment(id,memberId); }
}
