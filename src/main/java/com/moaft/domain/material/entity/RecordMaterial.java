package com.moaft.domain.material.entity;

import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.entity.ProductionStep;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.record.entity.VariationItem;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "record_material")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecordMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false)
    private Record record;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "media_asset_id")
    private MediaAsset mediaAsset;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_step_id")
    private ProductionStep productionStep;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variation_item_id")
    private VariationItem variationItem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private MaterialType materialType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private MaterialRole materialRole;

    @Column(columnDefinition = "TEXT")
    private String textContent;

    @Column(length = 2000)
    private String externalUrl;

    @Column(nullable = false)
    private Integer displayOrder = 0;

    // 기록에 연결되는 자료 하나를 만든다.
    // 파일이면 mediaAsset, 텍스트면 textContent, 링크면 externalUrl에만 값이 들어간다.
    public static RecordMaterial create(Record record, MediaAsset mediaAsset, MaterialType materialType,
                                        MaterialRole materialRole, String textContent, String externalUrl,
                                        int displayOrder) {
        RecordMaterial recordMaterial = new RecordMaterial();
        recordMaterial.record = record;
        recordMaterial.mediaAsset = mediaAsset;
        recordMaterial.materialType = materialType;
        recordMaterial.materialRole = materialRole;
        recordMaterial.textContent = textContent;
        recordMaterial.externalUrl = externalUrl;
        recordMaterial.displayOrder = displayOrder;
        return recordMaterial;
    }
}