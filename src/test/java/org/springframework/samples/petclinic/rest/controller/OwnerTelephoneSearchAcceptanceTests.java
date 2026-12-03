package org.springframework.samples.petclinic.rest.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.samples.petclinic.mapper.OwnerMapper;
import org.springframework.samples.petclinic.rest.advice.ExceptionControllerAdvice;
import org.springframework.samples.petclinic.rest.controller.v1.OwnerRestControllerV1;
import org.springframework.samples.petclinic.rest.dto.OwnerDto;
import org.springframework.samples.petclinic.service.ClinicService;
import org.springframework.samples.petclinic.service.clinicService.ApplicationTestConfig;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP acceptance checks for V1 owner telephone search.
 * Stubs return the unfiltered candidate set from the existing list methods.
 */
@SpringBootTest
@ContextConfiguration(classes = ApplicationTestConfig.class)
@WebAppConfiguration
class OwnerTelephoneSearchAcceptanceTests {

    @Autowired
    private OwnerRestControllerV1 ownerRestControllerV1;

    @Autowired
    private OwnerMapper ownerMapper;

    @MockitoBean
    private ClinicService clinicService;

    private MockMvc mockMvc;

    private List<OwnerDto> owners;

    @BeforeEach
    void initOwners() {
        this.mockMvc = MockMvcBuilders.standaloneSetup(ownerRestControllerV1)
            .setControllerAdvice(new ExceptionControllerAdvice())
            .build();
        owners = new ArrayList<>();
        owners.add(new OwnerDto().id(1).firstName("George").lastName("Franklin")
            .address("110 W. Liberty St.").city("Madison").telephone("6085551023"));
        owners.add(new OwnerDto().id(2).firstName("Betty").lastName("Davis")
            .address("638 Cardinal Ave.").city("Sun Prairie").telephone("6085551749"));
        owners.add(new OwnerDto().id(3).firstName("Eduardo").lastName("Rodriquez")
            .address("2693 Commerce St.").city("McFarland").telephone("6085558763"));
        owners.add(new OwnerDto().id(4).firstName("Harold").lastName("Davis")
            .address("563 Friendly St.").city("Windsor").telephone("6085553198"));
    }

    @Test
    @WithMockUser(roles = "OWNER_ADMIN")
    void exactTelephoneReturnsOnlyMatchingOwner() throws Exception {
        given(this.clinicService.findAllOwners()).willReturn(ownerMapper.toOwners(owners));

        this.mockMvc.perform(get("/api/owners?telephone=6085551749")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/json"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(2))
            .andExpect(jsonPath("$[0].telephone").value("6085551749"));
    }

    @Test
    @WithMockUser(roles = "OWNER_ADMIN")
    void unknownTelephoneReturnsEmptyOk() throws Exception {
        given(this.clinicService.findAllOwners()).willReturn(ownerMapper.toOwners(owners));

        this.mockMvc.perform(get("/api/owners?telephone=0000000000")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/json"))
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(roles = "OWNER_ADMIN")
    void lastNameAndTelephoneBothNarrowTheList() throws Exception {
        List<OwnerDto> davis = List.of(owners.get(1), owners.get(3));
        given(this.clinicService.findOwnerByLastName("Davis")).willReturn(ownerMapper.toOwners(davis));

        this.mockMvc.perform(get("/api/owners?lastName=Davis&telephone=6085551749")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/json"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(2));
    }

    @Test
    @WithMockUser(roles = "OWNER_ADMIN")
    void activeTelephoneWithNoMatchReturnsEmptyOk() throws Exception {
        given(this.clinicService.findOwnerByLastName("Nobody"))
            .willReturn(ownerMapper.toOwners(List.of()));

        this.mockMvc.perform(get("/api/owners?lastName=Nobody&telephone=6085551749")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/json"))
            .andExpect(jsonPath("$.length()").value(0));
    }
}
