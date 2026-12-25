package com.moaft.domain.record.enums;

import com.moaft.domain.material.enums.MaterialType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
@Getter
@RequiredArgsConstructor
public enum Category {
    // 이미지
    IMAGE_ILLUSTRATION(MaterialType.IMAGE, "일러스트"),
    IMAGE_3D(MaterialType.IMAGE, "3D 이미지"),
    IMAGE_PHOTO(MaterialType.IMAGE, "사진·실사"),
    IMAGE_GRAPHIC_POSTER(MaterialType.IMAGE, "그래픽·포스터"),
    IMAGE_CHARACTER(MaterialType.IMAGE, "캐릭터"),
    IMAGE_UI_DESIGN(MaterialType.IMAGE, "UI·디자인"),
    IMAGE_ETC(MaterialType.IMAGE, "기타"),

    // 영상
    VIDEO_SHORT_FORM(MaterialType.VIDEO, "숏폼·릴스"),
    VIDEO_ANIMATION(MaterialType.VIDEO, "애니메이션"),
    VIDEO_MOTION_GRAPHIC(MaterialType.VIDEO, "모션그래픽"),
    VIDEO_ADVERTISEMENT(MaterialType.VIDEO, "광고 영상"),
    VIDEO_TUTORIAL(MaterialType.VIDEO, "튜토리얼 영상"),
    VIDEO_ETC(MaterialType.VIDEO, "기타"),

    // 텍스트
    TEXT_WRITING(MaterialType.TEXT, "글쓰기"),
    TEXT_DEVELOPMENT(MaterialType.TEXT, "개발·코딩"),
    TEXT_EDUCATION(MaterialType.TEXT, "교육·학습"),
    TEXT_PLANNING(MaterialType.TEXT, "기획·아이디어"),
    TEXT_BUSINESS_DOCUMENT(MaterialType.TEXT, "업무·문서"),
    TEXT_RESEARCH(MaterialType.TEXT, "리서치·분석"),
    TEXT_MARKETING(MaterialType.TEXT, "마케팅·카피"),
    TEXT_ETC(MaterialType.TEXT, "기타"),

    // 결과물 링크
    LINK_WEBSITE(MaterialType.LINK, "웹사이트"),
    LINK_SERVICE(MaterialType.LINK, "서비스"),
    LINK_DOCUMENT(MaterialType.LINK, "문서"),
    LINK_ETC(MaterialType.LINK, "기타"),

    // 파일
    FILE_DOCUMENT(MaterialType.FILE, "문서"),
    FILE_PRESENTATION(MaterialType.FILE, "프레젠테이션"),
    FILE_SPREADSHEET(MaterialType.FILE, "스프레드시트"),
    FILE_DESIGN_SOURCE(MaterialType.FILE, "디자인 원본"),
    FILE_ARCHIVE(MaterialType.FILE, "압축 파일"),
    FILE_ETC(MaterialType.FILE, "기타"),
    ;

    private final MaterialType resultType;
    private final String displayName;

    public boolean belongsTo(MaterialType resultType) {
        return this.resultType == resultType;
    }
}
