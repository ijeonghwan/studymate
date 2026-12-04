package com.ssafy.studymate.mapper;
import com.ssafy.studymate.domain.Models.*;
import org.apache.ibatis.annotations.Param;
import java.util.List;
public interface CommunityMapper {
    Post post(long id);
    List<Post> posts(@Param("size") int size,@Param("offset") int offset);
    long countPosts();
    int insertPost(Post post);
    int updatePost(Post post);
    int deletePost(@Param("id") long id,@Param("memberId") long memberId);
    Comment comment(long id);
    List<Comment> comments(@Param("postId") long postId,@Param("size") int size,@Param("offset") int offset);
    long countComments(long postId);
    int insertComment(Comment comment);
    int updateComment(Comment comment);
    int deleteComment(@Param("id") long id,@Param("memberId") long memberId);
}
