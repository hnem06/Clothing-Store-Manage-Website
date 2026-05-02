package com.cuahang.quanao.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "store_settings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StoreSetting {

    @Id
    private Long id; // We will always use id=1

    @Column(name = "website_status", nullable = false)
    @Builder.Default
    private Boolean websiteStatus = true;

    private String address;
    private String hotline;
    private String email;
    
    @Column(name = "facebook_link")
    private String facebookLink;
    
    @Column(name = "instagram_link")
    private String instagramLink;
    
    @Column(name = "tiktok_link")
    private String tiktokLink;

    @Column(name = "copyright_text")
    private String copyrightText;
}
