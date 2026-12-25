package com.moaft.domain.record.enums;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
@Getter
@RequiredArgsConstructor
public enum Category {
    // 이미지
    IMAGE_ILLUSTRATION(ResultType.IMAGE, "일러스트"),
    IMAGE_3D(ResultType.IMAGE, "3D 이미지"),
    IMAGE_PHOTO(ResultType.IMAGE, "사진·실사"),
    IMAGE_GRAPHIC_POSTER(ResultType.IMAGE, "그래픽·포스터"),
    IMAGE_CHARACTER(ResultType.IMAGE, "캐릭터"),
    IMAGE_UI_DESIGN(ResultType.IMAGE, "UI·디자인"),
    IMAGE_ETC(ResultType.IMAGE, "기타"),

    // 영상
    VIDEO_SHORT_FORM(ResultType.VIDEO, "숏폼·릴스"),
    VIDEO_ANIMATION(ResultType.VIDEO, "애니메이션"),
    VIDEO_MOTION_GRAPHIC(ResultType.VIDEO, "모션그래픽"),
    VIDEO_ADVERTISEMENT(ResultType.VIDEO, "광고 영상"),
    VIDEO_TUTORIAL(ResultType.VIDEO, "튜토리얼 영상"),
    VIDEO_ETC(ResultType.VIDEO, "기타"),

    // 텍스트
    TEXT_WRITING(ResultType.TEXT, "글쓰기"),
    TEXT_DEVELOPMENT(ResultType.TEXT, "개발·코딩"),
    TEXT_EDUCATION(ResultType.TEXT, "교육·학습"),
    TEXT_PLANNING(ResultType.TEXT, "기획·아이디어"),
    TEXT_BUSINESS_DOCUMENT(ResultType.TEXT, "업무·문서"),
    TEXT_RESEARCH(ResultType.TEXT, "리서치·분석"),
    TEXT_MARKETING(ResultType.TEXT, "마케팅·카피"),
    TEXT_ETC(ResultType.TEXT, "기타"),

    // 결과물 링크
    LINK_WEBSITE(ResultType.LINK, "웹사이트"),
    LINK_SERVICE(ResultType.LINK, "서비스"),
    LINK_DOCUMENT(ResultType.LINK, "문서"),
    LINK_ETC(ResultType.LINK, "기타"),

    // 파일
    FILE_DOCUMENT(ResultType.FILE, "문서"),
    FILE_PRESENTATION(ResultType.FILE, "프레젠테이션"),
    FILE_SPREADSHEET(ResultType.FILE, "스프레드시트"),
    FILE_DESIGN_SOURCE(ResultType.FILE, "디자인 원본"),
    FILE_ARCHIVE(ResultType.FILE, "압축 파일"),
    FILE_ETC(ResultType.FILE, "기타"),
    ;

    private final ResultType resultType;
    private final String displayName;

    public boolean belongsTo(ResultType resultType) {
        return this.resultType == resultType;
    }
}
