package eu.flashsoft.automatic_data_disconnect;

interface IShellService {
    void destroy() = 16777114; // Required by Shizuku UserService
    int runCommand(String command) = 1;
}