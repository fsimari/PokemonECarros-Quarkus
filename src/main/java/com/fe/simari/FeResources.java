package com.fe.simari;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Path("/fe")
@Produces(MediaType.TEXT_PLAIN)
@Consumes(MediaType.TEXT_PLAIN)
public class FeResources {

    private int i = 0;

    @GET
    public int getI() {
        return i;
    }

    @GET
    @Path("/getDiferente")
    public int getDiferente(){
        return LocalDateTime.now().getNano();
    }

    @POST
    public void addI(){
        i++;
    }

    @DELETE
    public void removeI(){
        i--;
    }

    @PUT
    public void setI(int i) {
        this.i = i;
    }
}