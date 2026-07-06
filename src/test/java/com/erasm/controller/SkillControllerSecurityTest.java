package com.erasm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.erasm.dto.request.SkillRequest;
import com.erasm.dto.response.SkillResponse;
import com.erasm.service.SkillService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Full-context integration test that verifies role based access control
 * (@PreAuthorize) is genuinely enforced end-to-end through the real
 * SecurityConfig / JWT filter chain: any authenticated user can read the
 * skill catalog, but only ADMIN can create a skill, and an anonymous caller
 * is rejected outright.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SkillControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SkillService skillService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void getAllSkills_anyAuthenticatedRole_isAllowed() throws Exception {
        Mockito.when(skillService.getAllSkills()).thenReturn(List.of(new SkillResponse()));

        mockMvc.perform(get("/skills"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void addSkill_asNonAdmin_isForbidden() throws Exception {
        SkillRequest request = new SkillRequest();
        request.setName("Docker");

        mockMvc.perform(post("/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void addSkill_asAdmin_isAllowed() throws Exception {
        SkillRequest request = new SkillRequest();
        request.setName("Docker");

        SkillResponse response = new SkillResponse();
        response.setId(1L);
        response.setName("Docker");
        Mockito.when(skillService.addSkill(Mockito.any())).thenReturn(response);

        mockMvc.perform(post("/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isCreated());
    }

    @Test
    void getAllSkills_withoutAuthentication_isUnauthorized() throws Exception {
        mockMvc.perform(get("/skills"))
                .andExpect(status().isUnauthorized());
    }
}
