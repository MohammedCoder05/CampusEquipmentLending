package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.controller.LendingDeskProfileController;
import edu.sst.campusequipmentlending.exception.GlobalExceptionHandler;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = LendingDeskProfileController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerCatchAllTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LendingDeskProfileService profileService;

    @Test
    void unexpectedExceptionReturnsSafe500ErrorResponse() throws Exception {
        when(profileService.findById(1L)).thenThrow(new RuntimeException("Simulated database failure"));

        mockMvc.perform(get("/api/profiles/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status", is(500)))
                .andExpect(jsonPath("$.message", is("Internal server error")))
                .andExpect(jsonPath("$.path", is("/api/profiles/1")))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}
