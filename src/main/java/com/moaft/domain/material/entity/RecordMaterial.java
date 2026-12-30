package com.moaft.domain.material.entity;

import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.entity.ProductionStep;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.record.entity.VariationItem;
import jakarta.persistence.*;
import lombok.*;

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

    @Builder
    private RecordMaterial(Record record, VariationItem variationItem, MediaAsset mediaAsset,
                           MaterialType materialType, MaterialRole materialRole,
                           String textContent, String externalUrl, int displayOrder) {
        this.record = record;
        this.variationItem = variationItem;
        this.mediaAsset = mediaAsset;
        this.materialType = materialType;
        this.materialRole = materialRole;
        this.textContent = textContent;
        this.externalUrl = externalUrl;
        this.displayOrder = displayOrder;
    }

    // 같은 자료가 그대로 남을 때 순서만 바꾼다.
    public void changeDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}