package com.aws.sgmanager.dto;

import com.aws.sgmanager.model.SecurityGroupRule;
import com.aws.sgmanager.validation.CidrBlock;
import com.aws.sgmanager.validation.PortRange;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Security Group Rule DTO
 * - 입력 검증 강화: CIDR, Port 범위, Protocol 등
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecurityGroupRuleDTO {

    private String ruleId;

    @NotBlank(message = "IP protocol is required (tcp, udp, icmp, icmpv6, or -1 for all)")
    @Pattern(regexp = "^(tcp|udp|icmp|icmpv6|-1|\\d{1,3})$",
             message = "Invalid protocol. Must be tcp, udp, icmp, icmpv6, -1, or protocol number")
    private String ipProtocol;

    @PortRange(min = 0, max = 65535, nullable = true,
               message = "From port must be between 0 and 65535, or null for all protocols")
    private Integer fromPort;

    @PortRange(min = 0, max = 65535, nullable = true,
               message = "To port must be between 0 and 65535, or null for all protocols")
    private Integer toPort;

    @Size(max = 5, message = "Maximum 5 CIDR blocks allowed per rule")
    private List<@CidrBlock String> cidrBlocks;
    
    private List<String> ipv6CidrBlocks;
    
    private List<SecurityGroupReferenceDTO> securityGroupReferences;
    
    private List<PrefixListIdDTO> prefixListIds;
    
    private String description;
    
    private LocalDateTime expiryDate;
    
    private boolean autoDelete;
    
    private String createdBy;
    
    private LocalDateTime createdAt;
    
    private LocalDateTime updatedAt;
    
    private SecurityGroupRule.RuleType ruleType;
    
    // 추가 정보
    private boolean isExpired;
    
    private long daysUntilExpiry;
    
    private String portRange; // "80" or "80-443" or "All"
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SecurityGroupReferenceDTO {
        private String groupId;
        private String groupOwnerId;
        private String description;
        private String groupName; // 추가 정보
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PrefixListIdDTO {
        private String prefixListId;
        private String description;
    }
}
