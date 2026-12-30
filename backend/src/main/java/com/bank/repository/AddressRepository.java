package com.bank.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bank.entity.Address;

public interface AddressRepository extends JpaRepository<Address, Integer> {

    List<Address> findByCityIgnoreCase(String city);

    List<Address> findByCityIgnoreCaseAndStreetIgnoreCase(String city, String street);

    List<Address> findByPincode(String pincode);
}
