package ru.mirea.relogo.gall.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import ru.mirea.relogo.gall.domain.Client;

public interface ClientRepository
    extends JpaRepository<Client, UUID>, JpaSpecificationExecutor<Client> {}
