package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Address;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.AddressDTO;
import com.ecommerce.project.repositories.AddressRepository;
import com.ecommerce.project.util.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressServiceImpl implements AddressService {

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private IdGeneratorService idGeneratorService;

    @Autowired
    private AuthUtil authUtil;

    private AddressDTO toDto(Address a) {
        return new AddressDTO(
                a.getAddressId(),
                a.getPublicId(),
                a.getRecipientName(),
                a.getPhone(),
                a.getStreet(),
                a.getBuildingName(),
                a.getCity(),
                a.getState(),
                a.getCountry(),
                a.getPostalCode()
        );
    }

    @Override
    @Transactional
    public AddressDTO createAddress(AddressDTO addressDTO, User user) {
        Address address = new Address();
        address.setPublicId(idGeneratorService.nextAddressId());
        address.setRecipientName(addressDTO.getRecipientName().trim());
        address.setPhone(addressDTO.getPhone().trim());
        address.setStreet(addressDTO.getStreet().trim());
        address.setBuildingName(addressDTO.getBuildingName() != null && !addressDTO.getBuildingName().isBlank()
                ? addressDTO.getBuildingName().trim() : null);
        address.setCity(addressDTO.getCity().trim());
        address.setState(addressDTO.getState().trim());
        address.setCountry(addressDTO.getCountry().trim());
        address.setPostalCode(addressDTO.getPostalCode().trim());
        address.setUser(user);
        Address saved = addressRepository.save(address);
        return toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressDTO> getAddresses() {
        // Never leak other users' addresses: strictly return caller's own addresses
        Long userId = authUtil.loggedInUserId();
        return addressRepository.findByUserUserIdOrderByAddressIdDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AddressDTO getAddressesById(Long addressId) {
        Long userId = authUtil.loggedInUserId();
        Address address = addressRepository.findByAddressIdAndUserUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));
        return toDto(address);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressDTO> getUserAddresses(User user) {
        return addressRepository.findByUserUserIdOrderByAddressIdDesc(user.getUserId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public AddressDTO updateAddress(Long addressId, AddressDTO addressDTO) {
        Long userId = authUtil.loggedInUserId();
        Address addressFromDb = addressRepository.findByAddressIdAndUserUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));

        addressFromDb.setRecipientName(addressDTO.getRecipientName().trim());
        addressFromDb.setPhone(addressDTO.getPhone().trim());
        addressFromDb.setStreet(addressDTO.getStreet().trim());
        addressFromDb.setBuildingName(addressDTO.getBuildingName() != null && !addressDTO.getBuildingName().isBlank()
                ? addressDTO.getBuildingName().trim() : null);
        addressFromDb.setCity(addressDTO.getCity().trim());
        addressFromDb.setState(addressDTO.getState().trim());
        addressFromDb.setCountry(addressDTO.getCountry().trim());
        addressFromDb.setPostalCode(addressDTO.getPostalCode().trim());

        Address updated = addressRepository.save(addressFromDb);
        return toDto(updated);
    }

    @Override
    @Transactional
    public String deleteAddress(Long addressId) {
        Long userId = authUtil.loggedInUserId();
        Address addressFromDb = addressRepository.findByAddressIdAndUserUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));
        addressRepository.delete(addressFromDb);
        return "Address deleted successfully with addressId: " + addressId;
    }
}
