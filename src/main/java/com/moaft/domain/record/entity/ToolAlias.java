package com.moaft.domain.record.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tool_alias",
        uniqueConstraints = @UniqueConstraint(name = "UK_tool_alias", columnNames = {"tool_id", "alias"}),
        indexes = @Index(name = "IDX_tool_alias_alias", columnList = "alias"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ToolAlias {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tool_id", nullable = false)
    private Tool tool;

    @Column(nullable = false, length = 100)
    private String alias;
}
