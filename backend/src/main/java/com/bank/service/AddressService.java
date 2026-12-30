package com.bank.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bank.dto.BankDtos;
import com.bank.entity.Address;
import com.bank.entity.Bank;
import com.bank.exception.NotFoundException;
import com.bank.mapper.BankMapper;
import com.bank.repository.AddressRepository;
import com.bank.repository.BankRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final BankRepository bankRepository;

    @Transactional(readOnly = true)
    public BankDtos.AddressResponse getAddress(Integer addressId) {
        Address address = requireAddress(addressId);
        return BankMapper.toAddressResponse(address);
    }

    @Transactional(readOnly = true)
    public BankDtos.AddressResponse getBankAddress(Integer bankId) {
        Bank bank = bankRepository.findById(bankId)
                .orElseThrow(() -> new NotFoundException("Bank", bankId));
        if (bank.getAddress() == null) {
            throw new NotFoundException("Address for bank " + bankId);
        }
        return BankMapper.toAddressResponse(bank.getAddress());
    }

    @Transactional(readOnly = true)
    public List<BankDtos.AddressResponse> findByCity(String city) {
        List<Address> addresses = addressRepository.findByCityIgnoreCase(city.trim());
        if (addresses.isEmpty()) {
            throw new NotFoundException("No addresses found in " + city);
        }
        return addresses.stream().map(BankMapper::toAddressResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BankDtos.AddressResponse> findByCityAndStreet(String city, String street) {
        List<Address> addresses = addressRepository.findByCityIgnoreCaseAndStreetIgnoreCase(city.trim(), street.trim());
        if (addresses.isEmpty()) {
            throw new NotFoundException("No addresses found for the given city and street");
        }
        return addresses.stream().map(BankMapper::toAddressResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BankDtos.AddressResponse> findByPincode(String pincode) {
        List<Address> addresses = addressRepository.findByPincode(pincode.trim());
        if (addresses.isEmpty()) {
            throw new NotFoundException("No addresses found for pincode " + pincode);
        }
        return addresses.stream().map(BankMapper::toAddressResponse).toList();
    }

    @Transactional
    public BankDtos.AddressResponse updateAddress(Integer addressId, BankDtos.AddressRequest request) {
        Address address = requireAddress(addressId);
        address.setStreet(request.street().trim());
        address.setCity(request.city().trim());
        address.setState(request.state().trim());
        address.setPincode(request.pincode().trim());
        return BankMapper.toAddressResponse(addressRepository.save(address));
    }

    private Address requireAddress(Integer addressId) {
        return addressRepository.findById(addressId)
                .orElseThrow(() -> new NotFoundException("Address", addressId));
    }
}
