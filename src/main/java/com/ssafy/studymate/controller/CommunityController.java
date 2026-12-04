package com.ssafy.studymate.controller;
import com.ssafy.studymate.config.SessionAuth;
import com.ssafy.studymate.dto.*;
import com.ssafy.studymate.service.CommunityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequestMapping("/api/posts")
@Tag(name="03. 학습 팁 커뮤니티")
public class CommunityController {
    private final CommunityService service;
    public CommunityController(CommunityService service) { this.service=service; }
    @GetMapping @Operation(summary="게시글 목록")
    public Responses.Page<Responses.Post> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.posts(page,size); }
    @GetMapping("/{id}") @Operation(summary="게시글 상세")
    public Responses.Post detail(@PathVariable long id) { return service.post(id); }
    @PostMapping @Operation(summary="게시글 작성")
    public ResponseEntity<Responses.Post> create(@Valid @RequestBody Requests.Post body,HttpServletRequest req) {
        Responses.Post p=service.createPost(SessionAuth.memberId(req),body); return ResponseEntity.created(URI.create("/api/posts/"+p.id())).body(p);
    }
    @PutMapping("/{id}") @Operation(summary="본인 게시글 수정")
    public Responses.Post update(@PathVariable long id,@Valid @RequestBody Requests.Post body,HttpServletRequest req) { return service.updatePost(id,SessionAuth.memberId(req),body); }
    @DeleteMapping("/{id}") @Operation(summary="본인 게시글 및 하위 댓글 삭제")
    public ResponseEntity<Void> delete(@PathVariable long id,HttpServletRequest req) { service.deletePost(id,SessionAuth.memberId(req)); return ResponseEntity.noContent().build(); }
    @GetMapping("/{postId}/comments") @Operation(summary="댓글 목록")
    public Responses.Page<Responses.Comment> comments(@PathVariable long postId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.comments(postId,page,size); }
    @GetMapping("/{postId}/comments/{id}") @Operation(summary="댓글 상세")
    public Responses.Comment comment(@PathVariable long postId,@PathVariable long id) { return service.comment(postId,id); }
    @PostMapping("/{postId}/comments") @Operation(summary="댓글 작성")
    public ResponseEntity<Responses.Comment> createComment(@PathVariable long postId,@Valid @RequestBody Requests.Comment body,HttpServletRequest req) {
        Responses.Comment c=service.createComment(postId,SessionAuth.memberId(req),body);
        return ResponseEntity.created(URI.create("/api/posts/"+postId+"/comments/"+c.id())).body(c);
    }
    @PutMapping("/{postId}/comments/{id}") @Operation(summary="본인 댓글 수정")
    public Responses.Comment updateComment(@PathVariable long postId,@PathVariable long id,@Valid @RequestBody Requests.Comment body,HttpServletRequest req) { return service.updateComment(postId,id,SessionAuth.memberId(req),body); }
    @DeleteMapping("/{postId}/comments/{id}") @Operation(summary="본인 댓글 삭제")
    public ResponseEntity<Void> deleteComment(@PathVariable long postId,@PathVariable long id,HttpServletRequest req) { service.deleteComment(postId,id,SessionAuth.memberId(req)); return ResponseEntity.noContent().build(); }
}
