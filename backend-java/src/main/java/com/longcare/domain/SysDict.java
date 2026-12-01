package com.longcare.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "sys_dict")
public class SysDict {
    @Id
    private String id;
    @Column(nullable = false)
    private String dictType;
    @Column(nullable = false)
    private String code;
    @Column(nullable = false)
    private String label;
    private Integer sortOrder = 1;
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getDictType() { return dictType; }
    public void setDictType(String dictType) { this.dictType = dictType; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
