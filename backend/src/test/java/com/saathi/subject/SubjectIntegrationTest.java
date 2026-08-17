package com.saathi.subject;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.auth.dto.RegisterRequest;
import com.saathi.auth.security.JwtTokenProvider;
import com.saathi.auth.service.AuthService;
import com.saathi.common.enums.SubjectCategory;
import com.saathi.subject.dto.SubjectCreateRequest;
import com.saathi.subject.dto.SubjectDto;
import com.saathi.subject.dto.SubjectUpdateRequest;
import com.saathi.user.dto.UserDto;
import com.saathi.user.entity.User;
import com.saathi.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SubjectIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;

    @BeforeEach
    void setUp() {
        UserDto dtoA = authService.register(new RegisterRequest("usera@saathi.org", "Pass123!", "User", "A", "UserA"));
        UserDto dtoB = authService.register(new RegisterRequest("userb@saathi.org", "Pass123!", "User", "B", "UserB"));

        userA = userRepository.findById(dtoA.getId()).orElseThrow();
        userB = userRepository.findById(dtoB.getId()).orElseThrow();

        tokenA = jwtTokenProvider.generateAccessToken(userA);
        tokenB = jwtTokenProvider.generateAccessToken(userB);
    }

    @Test
    @DisplayName("Create, Read, Update, and Delete Subject Flow")
    void testSubjectCrudLifecycle() throws Exception {
        // 1. Create Subject
        SubjectCreateRequest createReq = new SubjectCreateRequest(
                "Data Structures",
                "CS201",
                "#4F46E5",
                SubjectCategory.ACADEMIC
        );

        MvcResult createResult = mockMvc.perform(post("/api/subjects")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Data Structures"))
                .andExpect(jsonPath("$.data.code").value("CS201"))
                .andReturn();

        String responseBody = createResult.getResponse().getContentAsString();
        String subjectIdStr = objectMapper.readTree(responseBody).get("data").get("id").asText();
        UUID subjectId = UUID.fromString(subjectIdStr);

        // 2. Get User Subjects
        mockMvc.perform(get("/api/subjects")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(subjectIdStr));

        // 3. Update Subject
        SubjectUpdateRequest updateReq = new SubjectUpdateRequest(
                "Advanced Data Structures & Algorithms",
                "CS202",
                "#10B981",
                SubjectCategory.COMPETITIVE
        );

        mockMvc.perform(patch("/api/subjects/" + subjectId)
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Advanced Data Structures & Algorithms"))
                .andExpect(jsonPath("$.data.colorCode").value("#10B981"));

        // 4. Delete Subject
        mockMvc.perform(delete("/api/subjects/" + subjectId)
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 5. Verify List is Empty
        mockMvc.perform(get("/api/subjects")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    @DisplayName("Prevent User B from Accessing or Modifying User A's Subject")
    void testMultiUserSubjectIsolation() throws Exception {
        // User A creates subject
        SubjectCreateRequest createReq = new SubjectCreateRequest(
                "User A Private Subject",
                "PRIV101",
                "#6366F1",
                SubjectCategory.PERSONAL
        );

        MvcResult createResult = mockMvc.perform(post("/api/subjects")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();

        String subjectIdStr = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("data").get("id").asText();

        // User B tries to update User A's subject -> Rejection
        SubjectUpdateRequest updateReq = new SubjectUpdateRequest(
                "Hacked Subject Name",
                "HACK",
                "#FF0000",
                SubjectCategory.SKILL
        );

        mockMvc.perform(patch("/api/subjects/" + subjectIdStr)
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isBadRequest());

        // User B tries to delete User A's subject -> Rejection
        mockMvc.perform(delete("/api/subjects/" + subjectIdStr)
                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest());
    }
}
