package br.com.bancoelas.repository;

import br.com.bancoelas.model.Conta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    boolean existsByNumero(String numero);

    Optional<Conta> findByNumero(String numero);

    List<Conta> findByClienteId(Long clienteId);
}