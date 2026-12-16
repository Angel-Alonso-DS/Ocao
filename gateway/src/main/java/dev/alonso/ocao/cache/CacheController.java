package dev.alonso.ocao.cache;

import org.springframework.web.bind.annotation.*;

@RestController

public class CacheController {

  @GetMapping("/hola")
  public String holaMundo() {
    return "Hola mundo";
  }
}
