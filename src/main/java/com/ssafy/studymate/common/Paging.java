package com.ssafy.studymate.common;
public record Paging(int page,int size,int offset) {
    public static Paging of(int page,int size) {
        if(page<0 || page>100000 || size<1 || size>100) throw ApiException.badRequest("page는 0~100000, size는 1~100이어야 합니다.");
        return new Paging(page,size,page*size);
    }
}
