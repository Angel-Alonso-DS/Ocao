{
  description = "Ocao tecnologias y dependencias, Java25, gradle";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-26.05";

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";
      pkgs = nixpkgs.legacyPackages.${system};

      infraTools = with pkgs; [
        jq
        postgresql
        redis
      ];

      backendTools = with pkgs; [
        jdk25
        gradle_9
      ];

      frontendTools = with pkgs; [
        nodejs_22
        pnpm
      ];
    in
    {
      devShells.${system} = {
        # Entorno por defecto (Backend + Infra)
        default = pkgs.mkShell {
          packages = infraTools ++ backendTools;
          JAVA_HOME = "${pkgs.jdk25.home}";
        };

        # Solo Frontend (nix develop .#frontend)
        frontend = pkgs.mkShell {
          packages = infraTools ++ frontendTools;
        };

        # Entorno completo (nix develop .#full)
        full = pkgs.mkShell {
          packages = infraTools ++ backendTools ++ frontendTools;
          JAVA_HOME = "${pkgs.jdk25.home}";
        };
      };
    };
}